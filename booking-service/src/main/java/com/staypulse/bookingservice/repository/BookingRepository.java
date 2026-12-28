package com.staypulse.bookingservice.repository;

import com.staypulse.bookingservice.entity.Booking;
import com.staypulse.bookingservice.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("""
        SELECT COUNT(b) > 0 FROM Booking b
        WHERE b.roomId = :roomId
          AND b.status IN (com.staypulse.bookingservice.entity.BookingStatus.CONFIRMED,
                           com.staypulse.bookingservice.entity.BookingStatus.CHECKED_IN)
          AND b.checkInDate < :checkOutDate
          AND b.checkOutDate > :checkInDate
    """)
    boolean existsOverlappingBooking(
            @Param("roomId") Long roomId,
            @Param("checkInDate") LocalDate checkInDate,
            @Param("checkOutDate") LocalDate checkOutDate
    );

    @Query("""
        SELECT DISTINCT b.roomId FROM Booking b
        WHERE b.hotelId = :hotelId
          AND b.status IN (com.staypulse.bookingservice.entity.BookingStatus.CONFIRMED,
                           com.staypulse.bookingservice.entity.BookingStatus.CHECKED_IN)
          AND b.checkInDate < :checkOutDate
          AND b.checkOutDate > :checkInDate
    """)
    List<Long> findUnavailableRoomIds(
            @Param("hotelId") Long hotelId,
            @Param("checkInDate") LocalDate checkInDate,
            @Param("checkOutDate") LocalDate checkOutDate
    );

    List<Booking> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<Booking> findByHotelIdOrderByCheckInDateAsc(Long hotelId);

    List<Booking> findByHotelManagerIdOrderByCheckInDateAsc(Long hotelManagerId);

    List<Booking> findAllByOrderByCreatedAtDesc();

    List<Booking> findByStatusOrderByCreatedAtDesc(BookingStatus status);
}
