package com.staypulse.paymentservice.event;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentEvent(
    String eventId,
    String eventType,
    Instant occurredAt,
    Long paymentId,
    String paymentReference,
    String invoiceNumber,
    Long bookingId,
    String bookingReference,
    Long customerId,
    String customerEmail,
    BigDecimal amount,
    String currency,
    String status
) {}
