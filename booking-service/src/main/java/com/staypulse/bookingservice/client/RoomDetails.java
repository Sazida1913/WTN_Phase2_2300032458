package com.staypulse.bookingservice.client;

import java.math.BigDecimal;

public record RoomDetails(
    Long id,
    Long hotelId,
    String roomNumber,
    String category,
    BigDecimal pricePerNight,
    Integer capacity,
    boolean active
) {}
