package com.staypulse.roomservice.client;

import java.math.BigDecimal;

public record HotelSummary(
    Long id,
    String name,
    String city,
    Long managerId,
    String approvalStatus,
    BigDecimal startingPrice
) {}
