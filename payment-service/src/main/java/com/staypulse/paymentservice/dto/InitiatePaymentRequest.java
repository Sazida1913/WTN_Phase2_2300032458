package com.staypulse.paymentservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record InitiatePaymentRequest(
    @NotNull(message = "Booking ID is required")
    Long bookingId,

    @Pattern(regexp = "^(INR|USD)$", message = "Supported currencies are INR and USD")
    String currency
) {}
