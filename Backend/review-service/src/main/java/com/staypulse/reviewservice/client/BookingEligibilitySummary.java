package com.staypulse.reviewservice.client;

public record BookingEligibilitySummary(
    Long id,
    Long hotelId,
    Long customerId,
    String customerEmail,
    String status
) {}
