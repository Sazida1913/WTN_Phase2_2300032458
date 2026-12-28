package com.staypulse.paymentservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VerifyPaymentRequest(
    @NotBlank(message = "Provider order ID is required")
    @Size(max = 100)
    String providerOrderId,

    @NotBlank(message = "Provider payment ID is required")
    @Size(max = 100)
    String providerPaymentId,

    @NotBlank(message = "Provider signature is required")
    @Size(max = 256)
    String providerSignature
) {}
