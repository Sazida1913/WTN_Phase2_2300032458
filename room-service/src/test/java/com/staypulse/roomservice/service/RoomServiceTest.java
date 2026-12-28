package com.staypulse.roomservice.service;

import com.staypulse.roomservice.client.BookingServiceClient;
import com.staypulse.roomservice.client.HotelServiceClient;
import com.staypulse.roomservice.client.HotelSummary;
import com.staypulse.roomservice.dto.RoomRequest;
import com.staypulse.roomservice.dto.RoomResponse;
import com.staypulse.roomservice.entity.Room;
import com.staypulse.roomservice.entity.RoomCategory;
import com.staypulse.roomservice.exception.DuplicateRoomException;
import com.staypulse.roomservice.repository.RoomRepository;
import com.staypulse.roomservice.security.JwtPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock private RoomRepository roomRepository;
    @Mock private HotelServiceClient hotelServiceClient;
    @Mock private BookingServiceClient bookingServiceClient;

    private RoomService roomService;
    private JwtPrincipal manager;
    private JwtPrincipal otherManager;

    @BeforeEach
    void setUp() {
        roomService = new RoomService(roomRepository, hotelServiceClient, bookingServiceClient);
        manager = new JwtPrincipal(10L, "mgr@staypulse.com", "MANAGER");
        otherManager = new JwtPrincipal(20L, "other@staypulse.com", "MANAGER");
    }

    private Room room(Long id, Long hotelId, String num, int capacity, BigDecimal price) {
        Room r = new Room();
        r.setId(id);
        r.setHotelId(hotelId);
        r.setRoomNumber(num);
        r.setCategory(RoomCategory.DELUXE);
        r.setPricePerNight(price);
        r.setCapacity(capacity);
        r.setActive(true);
        return r;
    }

    @Test
    void addRoomChecksOwnershipAndPreventsDuplicates() {
        when(hotelServiceClient.getHotelById(1L, "Bearer t"))
                .thenReturn(new HotelSummary(1L, "Taj", "Hyderabad", 10L, "APPROVED", BigDecimal.valueOf(3500)));
        when(roomRepository.existsByHotelIdAndRoomNumberIgnoreCase(1L, "101")).thenReturn(true);

        RoomRequest req = new RoomRequest(1L, "101", RoomCategory.DELUXE, null, BigDecimal.valueOf(3500), 2, null, true);
        assertThrows(DuplicateRoomException.class, () -> roomService.addRoom(req, manager, "Bearer t"));
    }

    @Test
    void nonOwnerManagerCannotAddRoom() {
        when(hotelServiceClient.getHotelById(1L, "Bearer t"))
                .thenReturn(new HotelSummary(1L, "Taj", "Hyderabad", 10L, "APPROVED", BigDecimal.valueOf(3500)));

        RoomRequest req = new RoomRequest(1L, "102", RoomCategory.SUITE, null, BigDecimal.valueOf(6000), 4, null, true);
        assertThrows(AccessDeniedException.class, () -> roomService.addRoom(req, otherManager, "Bearer t"));
    }

    @Test
    void findAvailableRoomsFiltersByCapacityAndBookedIds() {
        LocalDate checkIn = LocalDate.now().plusDays(5);
        LocalDate checkOut = LocalDate.now().plusDays(8);

        Room r1 = room(1L, 10L, "101", 2, BigDecimal.valueOf(3000));
        Room r2 = room(2L, 10L, "102", 4, BigDecimal.valueOf(5000));
        Room r3 = room(3L, 10L, "103", 1, BigDecimal.valueOf(2000));

        when(bookingServiceClient.getUnavailableRoomIds(10L, checkIn, checkOut)).thenReturn(Set.of(1L));
        when(roomRepository.findByHotelIdAndActiveTrueOrderByPricePerNightAsc(10L)).thenReturn(List.of(r3, r1, r2));

        List<RoomResponse> available = roomService.findAvailableRooms(10L, checkIn, checkOut, 2);
        assertEquals(1, available.size());
        assertEquals(2L, available.get(0).id());
    }

    @Test
    void findAvailableRoomsRejectsInvalidDateRange() {
        LocalDate checkIn = LocalDate.now().plusDays(5);
        assertThrows(IllegalArgumentException.class, () -> roomService.findAvailableRooms(1L, checkIn, checkIn, 1));
        assertThrows(
                IllegalArgumentException.class,
                () -> roomService.findAvailableRooms(1L, LocalDate.now().minusDays(1), checkIn, 1)
        );
    }

    @Test
    void toggleAvailabilityUpdatesRoomFlag() {
        Room r = room(1L, 10L, "101", 2, BigDecimal.valueOf(3000));
        when(roomRepository.findById(1L)).thenReturn(Optional.of(r));
        when(hotelServiceClient.getHotelById(10L, "Bearer t"))
                .thenReturn(new HotelSummary(10L, "Taj", "Hyderabad", 10L, "APPROVED", BigDecimal.valueOf(3000)));
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));

        RoomResponse updated = roomService.toggleAvailability(1L, false, manager, "Bearer t");
        assertFalse(updated.active());
    }
}
