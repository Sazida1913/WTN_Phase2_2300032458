package com.staypulse.roomservice.dto;

import com.staypulse.roomservice.entity.RoomCategory;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record RoomRequest(
    @NotNull(message = "Hotel ID is required")
    Long hotelId,

    @NotBlank(message = "Room number is required")
    @Size(max = 30, message = "Room number must not exceed 30 characters")
    String roomNumber,

    @NotNull(message = "Room category is required")
    RoomCategory category,

    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    String description,

    @NotNull(message = "Price per night is required")
    @DecimalMin(value = "1.00", message = "Price per night must be positive")
    BigDecimal pricePerNight,

    @NotNull(message = "Capacity is required")
    @Min(value = 1, message = "Capacity must be at least 1")
    @Max(value = 20, message = "Capacity must not exceed 20")
    Integer capacity,

    @Size(max = 500, message = "Amenities must not exceed 500 characters")
    String amenities,

    Boolean active
) {}
