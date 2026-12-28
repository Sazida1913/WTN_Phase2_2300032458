package com.staypulse.paymentservice.dto;

import com.staypulse.paymentservice.entity.PaymentStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record InvoiceResponse(
    String invoiceNumber,
    String paymentReference,
    String bookingReference,
    Long bookingId,
    String customerEmail,
    BigDecimal amount,
    String currency,
    String provider,
    String providerPaymentId,
    PaymentStatus status,
    LocalDateTime issuedAt
) {}
