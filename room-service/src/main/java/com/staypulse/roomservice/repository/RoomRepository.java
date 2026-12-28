package com.staypulse.roomservice.repository;

import com.staypulse.roomservice.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoomRepository extends JpaRepository<Room, Long> {
    List<Room> findByHotelIdOrderByPricePerNightAsc(Long hotelId);
    List<Room> findByHotelIdAndActiveTrueOrderByPricePerNightAsc(Long hotelId);
    boolean existsByHotelIdAndRoomNumberIgnoreCase(Long hotelId, String roomNumber);
    boolean existsByHotelIdAndRoomNumberIgnoreCaseAndIdNot(Long hotelId, String roomNumber, Long id);
}
