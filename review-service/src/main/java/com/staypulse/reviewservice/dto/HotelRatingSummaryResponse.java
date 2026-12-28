package com.staypulse.reviewservice.dto;

import java.util.List;

public record HotelRatingSummaryResponse(
    Long hotelId,
    double averageRating,
    long reviewCount,
    List<ReviewResponse> reviews
) {}
