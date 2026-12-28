package com.staypulse.hotelservice.dto;

import com.staypulse.hotelservice.entity.ApprovalStatus;
import com.staypulse.hotelservice.entity.Hotel;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record HotelResponse(
    Long id,
    String name,
    String description,
    String city,
    String address,
    String state,
    String country,
    String amenities,
    BigDecimal rating,
    BigDecimal startingPrice,
    String imageUrl,
    Long managerId,
    String managerEmail,
    ApprovalStatus approvalStatus,
    String rejectionReason,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public static HotelResponse from(Hotel h) {
        return new HotelResponse(
            h.getId(),
            h.getName(),
            h.getDescription(),
            h.getCity(),
            h.getAddress(),
            h.getState(),
            h.getCountry(),
            h.getAmenities(),
            h.getRating(),
            h.getStartingPrice(),
            h.getImageUrl(),
            h.getManagerId(),
            h.getManagerEmail(),
            h.getApprovalStatus(),
            h.getRejectionReason(),
            h.getCreatedAt(),
            h.getUpdatedAt()
        );
    }
}
