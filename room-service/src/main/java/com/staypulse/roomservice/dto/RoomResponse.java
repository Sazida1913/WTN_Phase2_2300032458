package com.staypulse.roomservice.dto;

import com.staypulse.roomservice.entity.Room;
import com.staypulse.roomservice.entity.RoomCategory;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RoomResponse(
    Long id,
    Long hotelId,
    String roomNumber,
    RoomCategory category,
    String description,
    BigDecimal pricePerNight,
    Integer capacity,
    String amenities,
    boolean active,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public static RoomResponse from(Room r) {
        return new RoomResponse(
            r.getId(),
            r.getHotelId(),
            r.getRoomNumber(),
            r.getCategory(),
            r.getDescription(),
            r.getPricePerNight(),
            r.getCapacity(),
            r.getAmenities(),
            r.isActive(),
            r.getCreatedAt(),
            r.getUpdatedAt()
        );
    }
}
