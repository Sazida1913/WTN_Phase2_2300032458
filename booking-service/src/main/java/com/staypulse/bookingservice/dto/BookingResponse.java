package com.staypulse.bookingservice.dto;

import com.staypulse.bookingservice.entity.Booking;
import com.staypulse.bookingservice.entity.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record BookingResponse(
    Long id,
    String bookingReference,
    Long customerId,
    String customerEmail,
    Long hotelId,
    String hotelName,
    String hotelCity,
    Long hotelManagerId,
    Long roomId,
    String roomNumber,
    String roomCategory,
    LocalDate checkInDate,
    LocalDate checkOutDate,
    Integer guests,
    Integer nights,
    BigDecimal pricePerNight,
    BigDecimal totalAmount,
    BookingStatus status,
    String specialRequests,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public static BookingResponse from(Booking b) {
        return new BookingResponse(
            b.getId(),
            b.getBookingReference(),
            b.getCustomerId(),
            b.getCustomerEmail(),
            b.getHotelId(),
            b.getHotelName(),
            b.getHotelCity(),
            b.getHotelManagerId(),
            b.getRoomId(),
            b.getRoomNumber(),
            b.getRoomCategory(),
            b.getCheckInDate(),
            b.getCheckOutDate(),
            b.getGuests(),
            b.getNights(),
            b.getPricePerNight(),
            b.getTotalAmount(),
            b.getStatus(),
            b.getSpecialRequests(),
            b.getCreatedAt(),
            b.getUpdatedAt()
        );
    }
}
