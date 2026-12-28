package com.staypulse.hotelservice.dto;

import java.math.BigDecimal;

public record HotelListingResponse(
    Long id,
    String externalId,
    String source,
    String name,
    String description,
    String city,
    String state,
    String country,
    String address,
    String amenities,
    BigDecimal rating,
    Integer reviewCount,
    Integer stars,
    BigDecimal startingPrice,
    String currency,
    boolean priceAvailable,
    String imageUrl,
    String phone,
    String website,
    String bookingUrl,
    String googleHotelsUrl,
    Double latitude,
    Double longitude,
    boolean bookableInternally
) {}
