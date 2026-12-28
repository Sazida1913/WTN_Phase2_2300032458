package com.staypulse.bookingservice.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "room_booking_locks")
public class RoomBookingLock {

    @Id
    private Long roomId;

    public RoomBookingLock() {}

    public RoomBookingLock(Long roomId) {
        this.roomId = roomId;
    }

    public Long getRoomId() {
        return roomId;
    }

    public void setRoomId(Long roomId) {
        this.roomId = roomId;
    }
}
