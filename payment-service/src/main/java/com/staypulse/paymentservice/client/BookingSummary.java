package com.staypulse.paymentservice.client;

import java.math.BigDecimal;

public record BookingSummary(
    Long id,
    String bookingReference,
    Long customerId,
    String customerEmail,
    Long hotelId,
    String hotelName,
    BigDecimal totalAmount,
    String status
) {}
