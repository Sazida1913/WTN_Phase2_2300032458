package com.staypulse.paymentservice.service;

import com.staypulse.paymentservice.client.BookingServiceClient;
import com.staypulse.paymentservice.client.BookingSummary;
import com.staypulse.paymentservice.dto.InitiatePaymentRequest;
import com.staypulse.paymentservice.dto.PaymentInitiationResponse;
import com.staypulse.paymentservice.dto.PaymentResponse;
import com.staypulse.paymentservice.dto.VerifyPaymentRequest;
import com.staypulse.paymentservice.entity.Payment;
import com.staypulse.paymentservice.entity.PaymentStatus;
import com.staypulse.paymentservice.event.PaymentEventProducer;
import com.staypulse.paymentservice.exception.PaymentProviderException;
import com.staypulse.paymentservice.exception.PaymentVerificationException;
import com.staypulse.paymentservice.provider.RazorpaySandboxClient;
import com.staypulse.paymentservice.repository.PaymentRepository;
import com.staypulse.paymentservice.security.JwtPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private BookingServiceClient bookingServiceClient;
    @Mock private RazorpaySandboxClient razorpayClient;
    @Mock private PaymentEventProducer eventProducer;

    private PaymentService paymentService;
    private JwtPrincipal customer;

    @BeforeEach
    void setUp() {
        paymentService = new PaymentService(paymentRepository, bookingServiceClient, razorpayClient, eventProducer);
        customer = new JwtPrincipal(5L, "cust@staypulse.com", "CUSTOMER");
    }

    @Test
    void initiatesPaymentUsingServerBookingAmount() {
        when(bookingServiceClient.getBookingById(10L, "Bearer t"))
                .thenReturn(new BookingSummary(10L, "SP-1234", 5L, "cust@staypulse.com", 1L, "Taj", BigDecimal.valueOf(9000), "CONFIRMED"));
        when(razorpayClient.createOrder(eq(900000L), eq("INR"), anyString())).thenReturn("order_test_123");
        when(razorpayClient.getKeyId()).thenReturn("rzp_test_abc");
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });

        PaymentInitiationResponse res = paymentService.initiatePayment(
                new InitiatePaymentRequest(10L, "INR"), customer, "Bearer t"
        );

        assertEquals("order_test_123", res.providerOrderId());
        assertEquals(900000L, res.amountInSubunits());
        assertEquals(PaymentStatus.INITIATED, res.payment().status());
    }

    @Test
    void failsExplicitlyWhenSandboxCredentialsMissing() {
        RazorpaySandboxClient unconfigured = new RazorpaySandboxClient("", "", "https://api.razorpay.com/v1");
        assertFalse(unconfigured.isConfigured());
        assertThrows(PaymentProviderException.class, () -> unconfigured.createOrder(10000, "INR", "PAY-1"));
    }

    @Test
    void verifiesValidSignatureGeneratesInvoiceAndPublishesKafkaEvent() {
        Payment p = new Payment();
        p.setId(1L);
        p.setPaymentReference("PAY-ABCD");
        p.setBookingId(10L);
        p.setBookingReference("SP-1234");
        p.setCustomerId(5L);
        p.setCustomerEmail("cust@staypulse.com");
        p.setAmount(BigDecimal.valueOf(9000));
        p.setCurrency("INR");
        p.setProviderOrderId("order_123");
        p.setStatus(PaymentStatus.INITIATED);

        when(paymentRepository.findByProviderOrderId("order_123")).thenReturn(Optional.of(p));
        when(razorpayClient.verifySignature("order_123", "pay_456", "valid_sig")).thenReturn(true);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentResponse res = paymentService.verifyPayment(
                new VerifyPaymentRequest("order_123", "pay_456", "valid_sig"), customer
        );

        assertEquals(PaymentStatus.COMPLETED, res.status());
        assertNotNull(res.invoiceNumber());
        assertTrue(res.invoiceNumber().startsWith("INV-"));
        verify(bookingServiceClient).notifyPaymentCompleted(10L, "PAY-ABCD");
        verify(eventProducer).publish(argThat(e -> "PaymentCompleted".equals(e.eventType())));
    }

    @Test
    void rejectsInvalidSignatureAndMarksPaymentFailed() {
        Payment p = new Payment();
        p.setId(1L);
        p.setCustomerId(5L);
        p.setProviderOrderId("order_123");
        p.setStatus(PaymentStatus.INITIATED);

        when(paymentRepository.findByProviderOrderId("order_123")).thenReturn(Optional.of(p));
        when(razorpayClient.verifySignature("order_123", "pay_456", "bad_sig")).thenReturn(false);

        assertThrows(PaymentVerificationException.class, () -> paymentService.verifyPayment(
                new VerifyPaymentRequest("order_123", "pay_456", "bad_sig"), customer
        ));
        assertEquals(PaymentStatus.FAILED, p.getStatus());
        verify(eventProducer, never()).publish(any());
        verify(bookingServiceClient, never()).notifyPaymentCompleted(any(), any());
    }
}
