package com.staypulse.reviewservice.dto;

import com.staypulse.reviewservice.entity.Review;
import java.time.LocalDateTime;

public record ReviewResponse(
    Long id,
    Long hotelId,
    Long bookingId,
    Long customerId,
    String customerEmail,
    Integer rating,
    String title,
    String comment,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public static ReviewResponse from(Review r) {
        return new ReviewResponse(
            r.getId(), r.getHotelId(), r.getBookingId(), r.getCustomerId(),
            r.getCustomerEmail(), r.getRating(), r.getTitle(), r.getComment(),
            r.getCreatedAt(), r.getUpdatedAt()
        );
    }
}
