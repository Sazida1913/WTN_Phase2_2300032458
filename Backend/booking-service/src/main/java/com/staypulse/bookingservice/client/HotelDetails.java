package com.staypulse.bookingservice.client;

public record HotelDetails(
    Long id,
    String name,
    String city,
    Long managerId,
    String approvalStatus
) {}
