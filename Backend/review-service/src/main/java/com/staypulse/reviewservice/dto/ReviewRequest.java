package com.staypulse.reviewservice.dto;

import jakarta.validation.constraints.*;

public record ReviewRequest(
    @NotNull(message = "Booking ID is required")
    Long bookingId,

    @NotNull(message = "Rating is required")
    @Min(value = 1, message = "Rating must be between 1 and 5")
    @Max(value = 5, message = "Rating must be between 1 and 5")
    Integer rating,

    @NotBlank(message = "Title is required")
    @Size(max = 120, message = "Title must not exceed 120 characters")
    String title,

    @NotBlank(message = "Comment is required")
    @Size(max = 1500, message = "Comment must not exceed 1500 characters")
    String comment
) {}
