package com.staypulse.bookingservice.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record CreateBookingRequest(
    @NotNull(message = "Hotel ID is required")
    Long hotelId,

    @NotNull(message = "Room ID is required")
    Long roomId,

    @NotNull(message = "Check-in date is required")
    LocalDate checkInDate,

    @NotNull(message = "Check-out date is required")
    LocalDate checkOutDate,

    @NotNull(message = "Number of guests is required")
    @Min(value = 1, message = "At least 1 guest is required")
    @Max(value = 20, message = "Guests cannot exceed 20")
    Integer guests,

    @Size(max = 500, message = "Special requests must not exceed 500 characters")
    String specialRequests
) {}
