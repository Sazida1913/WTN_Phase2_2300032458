package com.staypulse.bookingservice.repository;

import com.staypulse.bookingservice.entity.RoomBookingLock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RoomBookingLockRepository extends JpaRepository<RoomBookingLock, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM RoomBookingLock l WHERE l.roomId = :roomId")
    Optional<RoomBookingLock> findByRoomIdForUpdate(@Param("roomId") Long roomId);
}
