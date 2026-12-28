package com.staypulse.hotelservice.dto;

import java.util.List;

public record HotelSearchResponse(
    List<HotelListingResponse> results,
    int total,
    int stayPulseCount,
    int externalCount,
    int hiddenByPriceFilterCount,
    int hiddenByRatingFilterCount,
    List<String> providersUsed,
    boolean livePricingAvailable,
    String notice
) {}
