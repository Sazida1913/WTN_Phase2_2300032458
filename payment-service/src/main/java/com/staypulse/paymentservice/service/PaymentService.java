package com.staypulse.paymentservice.service;

import com.staypulse.paymentservice.client.BookingServiceClient;
import com.staypulse.paymentservice.client.BookingSummary;
import com.staypulse.paymentservice.dto.*;
import com.staypulse.paymentservice.entity.Payment;
import com.staypulse.paymentservice.entity.PaymentStatus;
import com.staypulse.paymentservice.event.PaymentEvent;
import com.staypulse.paymentservice.event.PaymentEventProducer;
import com.staypulse.paymentservice.exception.PaymentVerificationException;
import com.staypulse.paymentservice.exception.ResourceNotFoundException;
import com.staypulse.paymentservice.provider.RazorpaySandboxClient;
import com.staypulse.paymentservice.repository.PaymentRepository;
import com.staypulse.paymentservice.security.JwtPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingServiceClient bookingServiceClient;
    private final RazorpaySandboxClient razorpayClient;
    private final PaymentEventProducer eventProducer;

    public PaymentService(
            PaymentRepository paymentRepository,
            BookingServiceClient bookingServiceClient,
            RazorpaySandboxClient razorpayClient,
            PaymentEventProducer eventProducer) {
        this.paymentRepository = paymentRepository;
        this.bookingServiceClient = bookingServiceClient;
        this.razorpayClient = razorpayClient;
        this.eventProducer = eventProducer;
    }

    @Transactional
    public PaymentInitiationResponse initiatePayment(
            InitiatePaymentRequest request, JwtPrincipal principal, String authHeader) {
        BookingSummary booking = bookingServiceClient.getBookingById(request.bookingId(), authHeader);

        if (!"ADMIN".equals(principal.role()) && !booking.customerId().equals(principal.userId())) {
            throw new AccessDeniedException("You can only pay for your own bookings");
        }
        if ("CANCELLED".equalsIgnoreCase(booking.status())) {
            throw new IllegalStateException("Cannot initiate payment for a cancelled booking");
        }

        // Amount is strictly taken from BookingService, never from the frontend!
        BigDecimal amount = booking.totalAmount();
        String currency = request.currency() == null ? "INR" : request.currency();
        long amountSubunits = amount.multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP).longValueExact();

        String paymentRef = "PAY-" + shortCode();
        String orderId = razorpayClient.createOrder(amountSubunits, currency, paymentRef);

        Payment payment = new Payment();
        payment.setPaymentReference(paymentRef);
        payment.setBookingId(booking.id());
        payment.setBookingReference(booking.bookingReference());
        payment.setCustomerId(booking.customerId());
        payment.setCustomerEmail(booking.customerEmail());
        payment.setAmount(amount);
        payment.setCurrency(currency);
        payment.setProvider("RAZORPAY_TEST");
        payment.setProviderOrderId(orderId);
        payment.setStatus(PaymentStatus.INITIATED);
        Payment saved = paymentRepository.save(payment);

        return new PaymentInitiationResponse(
                PaymentResponse.from(saved),
                razorpayClient.getKeyId(),
                amountSubunits,
                currency,
                orderId
        );
    }

    @Transactional
    public PaymentResponse verifyPayment(VerifyPaymentRequest request, JwtPrincipal principal) {
        Payment payment = paymentRepository.findByProviderOrderId(request.providerOrderId().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Payment order not found"));

        if (!"ADMIN".equals(principal.role()) && !payment.getCustomerId().equals(principal.userId())) {
            throw new AccessDeniedException("You do not have permission to verify this payment");
        }
        if (payment.getStatus() == PaymentStatus.COMPLETED) {
            return PaymentResponse.from(payment);
        }

        boolean valid = razorpayClient.verifySignature(
                payment.getProviderOrderId(),
                request.providerPaymentId().trim(),
                request.providerSignature().trim()
        );
        if (!valid) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason("Invalid payment provider signature");
            paymentRepository.save(payment);
            throw new PaymentVerificationException("Payment signature verification failed");
        }

        payment.setProviderPaymentId(request.providerPaymentId().trim());
        payment.setStatus(PaymentStatus.COMPLETED);
        payment.setFailureReason(null);
        payment.setInvoiceNumber("INV-" + shortCode());
        Payment saved = paymentRepository.save(payment);

        bookingServiceClient.notifyPaymentCompleted(saved.getBookingId(), saved.getPaymentReference());
        eventProducer.publish(new PaymentEvent(
                UUID.randomUUID().toString(),
                "PaymentCompleted",
                Instant.now(),
                saved.getId(),
                saved.getPaymentReference(),
                saved.getInvoiceNumber(),
                saved.getBookingId(),
                saved.getBookingReference(),
                saved.getCustomerId(),
                saved.getCustomerEmail(),
                saved.getAmount(),
                saved.getCurrency(),
                saved.getStatus().name()
        ));

        return PaymentResponse.from(saved);
    }

    @Transactional
    public PaymentResponse refundPayment(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + paymentId));

        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            throw new IllegalStateException("Only completed payments can be refunded");
        }

        long amountSubunits = payment.getAmount().multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP).longValueExact();
        String refundId = razorpayClient.createRefund(payment.getProviderPaymentId(), amountSubunits);

        payment.setRefundId(refundId);
        payment.setStatus(PaymentStatus.REFUNDED);
        Payment saved = paymentRepository.save(payment);

        bookingServiceClient.notifyRefundCompleted(saved.getBookingId(), saved.getPaymentReference());
        eventProducer.publish(new PaymentEvent(
                UUID.randomUUID().toString(),
                "PaymentRefunded",
                Instant.now(),
                saved.getId(),
                saved.getPaymentReference(),
                saved.getInvoiceNumber(),
                saved.getBookingId(),
                saved.getBookingReference(),
                saved.getCustomerId(),
                saved.getCustomerEmail(),
                saved.getAmount(),
                saved.getCurrency(),
                saved.getStatus().name()
        ));
        return PaymentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getMyPayments(JwtPrincipal principal) {
        return paymentRepository.findByCustomerIdOrderByCreatedAtDesc(principal.userId())
                .stream().map(PaymentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getBookingPayments(Long bookingId, JwtPrincipal principal) {
        List<Payment> payments = paymentRepository.findByBookingIdOrderByCreatedAtDesc(bookingId);
        if (!"ADMIN".equals(principal.role()) && !"MANAGER".equals(principal.role())) {
            boolean ownsAll = payments.stream().allMatch(p -> p.getCustomerId().equals(principal.userId()));
            if (!ownsAll) {
                throw new AccessDeniedException("You do not have permission to view these payments");
            }
        }
        return payments.stream().map(PaymentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoice(Long paymentId, JwtPrincipal principal) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        if (!"ADMIN".equals(principal.role()) && !"MANAGER".equals(principal.role())
                && !payment.getCustomerId().equals(principal.userId())) {
            throw new AccessDeniedException("You do not have permission to view this invoice");
        }
        if (payment.getInvoiceNumber() == null) {
            throw new IllegalStateException("Invoice is available only after payment completion");
        }
        return new InvoiceResponse(
                payment.getInvoiceNumber(), payment.getPaymentReference(),
                payment.getBookingReference(), payment.getBookingId(),
                payment.getCustomerEmail(), payment.getAmount(), payment.getCurrency(),
                payment.getProvider(), payment.getProviderPaymentId(),
                payment.getStatus(), payment.getUpdatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> listAllForAdmin() {
        return paymentRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(PaymentResponse::from).toList();
    }

    private String shortCode() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }
}
