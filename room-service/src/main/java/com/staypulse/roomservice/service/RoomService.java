package com.staypulse.roomservice.service;

import com.staypulse.roomservice.client.BookingServiceClient;
import com.staypulse.roomservice.client.HotelServiceClient;
import com.staypulse.roomservice.client.HotelSummary;
import com.staypulse.roomservice.dto.RoomRequest;
import com.staypulse.roomservice.dto.RoomResponse;
import com.staypulse.roomservice.entity.Room;
import com.staypulse.roomservice.entity.RoomCategory;
import com.staypulse.roomservice.exception.DuplicateRoomException;
import com.staypulse.roomservice.exception.ResourceNotFoundException;
import com.staypulse.roomservice.repository.RoomRepository;
import com.staypulse.roomservice.security.JwtPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Service
public class RoomService {

    private static final long CATALOG_MANAGER_ID = 0L;

    private final RoomRepository roomRepository;
    private final HotelServiceClient hotelServiceClient;
    private final BookingServiceClient bookingServiceClient;

    public RoomService(
            RoomRepository roomRepository,
            HotelServiceClient hotelServiceClient,
            BookingServiceClient bookingServiceClient) {
        this.roomRepository = roomRepository;
        this.hotelServiceClient = hotelServiceClient;
        this.bookingServiceClient = bookingServiceClient;
    }

    @Transactional
    public List<RoomResponse> getRoomsByHotel(
            Long hotelId, boolean includeInactive, JwtPrincipal principal, String bearerHeader) {
        if (includeInactive) {
            if (principal == null) {
                throw new AccessDeniedException("Authentication required to view inactive rooms");
            }
            if (!"ADMIN".equals(principal.role())) {
                HotelSummary hotel = hotelServiceClient.getHotelById(hotelId, bearerHeader);
                if (!hotel.managerId().equals(principal.userId())) {
                    throw new AccessDeniedException("You do not have permission to view inactive rooms for this hotel");
                }
            }
            return roomRepository.findByHotelIdOrderByPricePerNightAsc(hotelId)
                    .stream().map(RoomResponse::from).toList();
        }
        List<Room> activeRooms = roomRepository.findByHotelIdAndActiveTrueOrderByPricePerNightAsc(hotelId);
        if (activeRooms.isEmpty()) {
            activeRooms = ensureDefaultRoomsForCatalogHotel(hotelId, bearerHeader);
        }
        return activeRooms.stream().map(RoomResponse::from).toList();
    }

    @Transactional
    public List<Room> ensureDefaultRoomsForCatalogHotel(Long hotelId, String bearerHeader) {
        List<Room> existing = roomRepository.findByHotelIdOrderByPricePerNightAsc(hotelId);
        if (!existing.isEmpty()) {
            return existing.stream().filter(Room::isActive).toList();
        }
        try {
            HotelSummary hotel = hotelServiceClient.getHotelById(hotelId, bearerHeader);
            if (hotel.managerId() == null || hotel.managerId() != CATALOG_MANAGER_ID) {
                // Never auto-repopulate rooms for manager-owned hotels.
                return List.of();
            }
            if (!"APPROVED".equalsIgnoreCase(hotel.approvalStatus())) {
                return List.of();
            }
            return provisionStandardInventory(hotel);
        } catch (RuntimeException ex) {
            return List.of();
        }
    }

    @Transactional
    public List<Room> provisionStandardInventory(HotelSummary hotel) {
        if (!roomRepository.findByHotelIdOrderByPricePerNightAsc(hotel.id()).isEmpty()) {
            return roomRepository.findByHotelIdAndActiveTrueOrderByPricePerNightAsc(hotel.id());
        }
        BigDecimal base = hotel.startingPrice() != null && hotel.startingPrice().compareTo(BigDecimal.ZERO) > 0
                ? hotel.startingPrice().setScale(2, RoundingMode.HALF_UP)
                : new BigDecimal("3200.00");

        List<Room> rooms = List.of(
                buildRoom(hotel.id(), "101", RoomCategory.STANDARD,
                        "Comfortable standard room with queen bed, work desk, and fast WiFi.",
                        base, 2, "WiFi, AC, TV, Hot Water"),
                buildRoom(hotel.id(), "201", RoomCategory.DELUXE,
                        "Spacious deluxe room with king bed, city view, and complimentary breakfast.",
                        base.multiply(new BigDecimal("1.30")).setScale(0, RoundingMode.HALF_UP).setScale(2),
                        2, "WiFi, AC, Breakfast, Mini Bar, Smart TV"),
                buildRoom(hotel.id(), "301", RoomCategory.EXECUTIVE,
                        "Executive room tailored for families and business travelers with lounge seating.",
                        base.multiply(new BigDecimal("1.60")).setScale(0, RoundingMode.HALF_UP).setScale(2),
                        3, "WiFi, AC, Breakfast, Lounge Access, Parking"),
                buildRoom(hotel.id(), "401", RoomCategory.SUITE,
                        "Luxury suite with separate living area, premium bath amenities, and dining nook.",
                        base.multiply(new BigDecimal("2.10")).setScale(0, RoundingMode.HALF_UP).setScale(2),
                        4, "WiFi, AC, Breakfast, Living Room, Bathtub, Late Checkout")
        );
        return roomRepository.saveAll(rooms);
    }

    private Room buildRoom(
            Long hotelId, String roomNumber, RoomCategory category, String description,
            BigDecimal price, int capacity, String amenities) {
        Room r = new Room();
        r.setHotelId(hotelId);
        r.setRoomNumber(roomNumber);
        r.setCategory(category);
        r.setDescription(description);
        r.setPricePerNight(price);
        r.setCapacity(capacity);
        r.setAmenities(amenities);
        r.setActive(true);
        return r;
    }

    @Transactional(readOnly = true)
    public RoomResponse getRoomById(Long id) {
        return RoomResponse.from(findRoomOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> findAvailableRooms(
            Long hotelId, LocalDate checkIn, LocalDate checkOut, int guests) {
        if (checkIn == null || checkOut == null) {
            throw new IllegalArgumentException("Check-in and check-out dates are required");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException("Check-out date must be after check-in date");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Check-in date cannot be in the past");
        }
        if (guests < 1) {
            throw new IllegalArgumentException("Guests must be at least 1");
        }

        Set<Long> unavailableIds = bookingServiceClient.getUnavailableRoomIds(hotelId, checkIn, checkOut);
        return roomRepository.findByHotelIdAndActiveTrueOrderByPricePerNightAsc(hotelId)
                .stream()
                .filter(room -> room.getCapacity() >= guests)
                .filter(room -> !unavailableIds.contains(room.getId()))
                .map(RoomResponse::from)
                .toList();
    }

    @Transactional
    public RoomResponse addRoom(RoomRequest request, JwtPrincipal principal, String bearerHeader) {
        verifyHotelOwnershipOrAdmin(request.hotelId(), principal, bearerHeader);

        String roomNumber = request.roomNumber().trim();
        if (roomRepository.existsByHotelIdAndRoomNumberIgnoreCase(request.hotelId(), roomNumber)) {
            throw new DuplicateRoomException(
                    "Room number " + roomNumber + " already exists in this hotel"
            );
        }

        Room room = new Room();
        room.setHotelId(request.hotelId());
        room.setRoomNumber(roomNumber);
        room.setCategory(request.category());
        room.setDescription(trimToNull(request.description()));
        room.setPricePerNight(request.pricePerNight());
        room.setCapacity(request.capacity());
        room.setAmenities(trimToNull(request.amenities()));
        room.setActive(request.active() == null || request.active());
        return RoomResponse.from(roomRepository.save(room));
    }

    @Transactional
    public RoomResponse updateRoom(Long id, RoomRequest request, JwtPrincipal principal, String bearerHeader) {
        Room room = findRoomOrThrow(id);
        verifyHotelOwnershipOrAdmin(room.getHotelId(), principal, bearerHeader);

        String roomNumber = request.roomNumber().trim();
        if (roomRepository.existsByHotelIdAndRoomNumberIgnoreCaseAndIdNot(room.getHotelId(), roomNumber, id)) {
            throw new DuplicateRoomException(
                    "Room number " + roomNumber + " already exists in this hotel"
            );
        }

        room.setRoomNumber(roomNumber);
        room.setCategory(request.category());
        room.setDescription(trimToNull(request.description()));
        room.setPricePerNight(request.pricePerNight());
        room.setCapacity(request.capacity());
        room.setAmenities(trimToNull(request.amenities()));
        if (request.active() != null) {
            room.setActive(request.active());
        }
        return RoomResponse.from(roomRepository.save(room));
    }

    @Transactional
    public RoomResponse toggleAvailability(Long id, boolean active, JwtPrincipal principal, String bearerHeader) {
        Room room = findRoomOrThrow(id);
        verifyHotelOwnershipOrAdmin(room.getHotelId(), principal, bearerHeader);
        room.setActive(active);
        return RoomResponse.from(roomRepository.save(room));
    }

    @Transactional
    public void deleteRoom(Long id, JwtPrincipal principal, String bearerHeader) {
        Room room = findRoomOrThrow(id);
        verifyHotelOwnershipOrAdmin(room.getHotelId(), principal, bearerHeader);
        roomRepository.delete(room);
    }

    private Room findRoomOrThrow(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));
    }

    private void verifyHotelOwnershipOrAdmin(Long hotelId, JwtPrincipal principal, String bearerHeader) {
        HotelSummary hotel = hotelServiceClient.getHotelById(hotelId, bearerHeader);
        if (!"ADMIN".equals(principal.role()) && !hotel.managerId().equals(principal.userId())) {
            throw new AccessDeniedException("You do not have permission to manage rooms for this hotel");
        }
    }

    private String trimToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
