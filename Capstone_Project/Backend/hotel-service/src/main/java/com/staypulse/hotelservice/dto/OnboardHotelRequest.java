package com.staypulse.hotelservice.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record OnboardHotelRequest(
    @NotBlank(message = "Hotel name is required")
    @Size(max = 150)
    String name,

    @Size(max = 1500)
    String description,

    @NotBlank(message = "City is required")
    @Size(max = 100)
    String city,

    @NotBlank(message = "Address is required")
    @Size(max = 250)
    String address,

    @Size(max = 100)
    String state,

    @Size(max = 100)
    String country,

    @Size(max = 500)
    String amenities,

    @DecimalMin("0.0")
    @DecimalMax("5.0")
    BigDecimal rating,

    @DecimalMin("1.00")
    @DecimalMax("250000.00")
    BigDecimal startingPrice,

    @Size(max = 500)
    String imageUrl
) {}
