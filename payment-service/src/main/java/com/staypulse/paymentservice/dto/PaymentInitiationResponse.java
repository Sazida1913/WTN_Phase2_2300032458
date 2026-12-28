package com.staypulse.paymentservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentInitiationResponse(
    PaymentResponse payment,
    String checkoutKeyId,
    long amountInSubunits,
    String currency,
    String providerOrderId
) {}
