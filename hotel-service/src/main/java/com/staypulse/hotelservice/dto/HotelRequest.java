package com.staypulse.hotelservice.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record HotelRequest(
    @NotBlank(message = "Hotel name is required")
    @Size(max = 150, message = "Hotel name must not exceed 150 characters")
    String name,

    @Size(max = 1500, message = "Description must not exceed 1500 characters")
    String description,

    @NotBlank(message = "City is required")
    @Size(max = 100, message = "City must not exceed 100 characters")
    String city,

    @NotBlank(message = "Address is required")
    @Size(max = 250, message = "Address must not exceed 250 characters")
    String address,

    @Size(max = 100, message = "State must not exceed 100 characters")
    String state,

    @Size(max = 100, message = "Country must not exceed 100 characters")
    String country,

    @Size(max = 500, message = "Amenities must not exceed 500 characters")
    String amenities,

    @DecimalMin(value = "0.0", message = "Rating must be at least 0.0")
    @DecimalMax(value = "5.0", message = "Rating must not exceed 5.0")
    BigDecimal rating,

    @NotNull(message = "Starting price is required")
    @DecimalMin(value = "1.00", message = "Starting price must be positive")
    BigDecimal startingPrice,

    @Size(max = 500, message = "Image URL must not exceed 500 characters")
    String imageUrl
) {}
