package com.staypulse.paymentservice.dto;

import com.staypulse.paymentservice.entity.Payment;
import com.staypulse.paymentservice.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponse(
    Long id,
    String paymentReference,
    String invoiceNumber,
    Long bookingId,
    String bookingReference,
    Long customerId,
    String customerEmail,
    BigDecimal amount,
    String currency,
    String provider,
    String providerOrderId,
    String providerPaymentId,
    String refundId,
    PaymentStatus status,
    String failureReason,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(
            p.getId(), p.getPaymentReference(), p.getInvoiceNumber(),
            p.getBookingId(), p.getBookingReference(),
            p.getCustomerId(), p.getCustomerEmail(),
            p.getAmount(), p.getCurrency(), p.getProvider(),
            p.getProviderOrderId(), p.getProviderPaymentId(),
            p.getRefundId(), p.getStatus(), p.getFailureReason(),
            p.getCreatedAt(), p.getUpdatedAt()
        );
    }
}
