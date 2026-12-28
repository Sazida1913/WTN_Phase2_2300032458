package com.staypulse.bookingservice.service;

import com.staypulse.bookingservice.client.HotelDetails;
import com.staypulse.bookingservice.client.HotelServiceClient;
import com.staypulse.bookingservice.client.RoomDetails;
import com.staypulse.bookingservice.client.RoomServiceClient;
import com.staypulse.bookingservice.dto.BookingResponse;
import com.staypulse.bookingservice.dto.CreateBookingRequest;
import com.staypulse.bookingservice.entity.Booking;
import com.staypulse.bookingservice.entity.BookingStatus;
import com.staypulse.bookingservice.entity.RoomBookingLock;
import com.staypulse.bookingservice.exception.BookingConflictException;
import com.staypulse.bookingservice.exception.ResourceNotFoundException;
import com.staypulse.bookingservice.repository.BookingRepository;
import com.staypulse.bookingservice.repository.RoomBookingLockRepository;
import com.staypulse.bookingservice.security.JwtPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final RoomBookingLockRepository lockRepository;
    private final HotelServiceClient hotelServiceClient;
    private final RoomServiceClient roomServiceClient;
    private final TransactionTemplate transactionTemplate;
    private final ConcurrentHashMap<Long, ReentrantLock> roomLocks = new ConcurrentHashMap<>();

    public BookingService(
            BookingRepository bookingRepository,
            RoomBookingLockRepository lockRepository,
            HotelServiceClient hotelServiceClient,
            RoomServiceClient roomServiceClient,
            PlatformTransactionManager transactionManager) {
        this.bookingRepository = bookingRepository;
        this.lockRepository = lockRepository;
        this.hotelServiceClient = hotelServiceClient;
        this.roomServiceClient = roomServiceClient;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public BookingResponse createBooking(CreateBookingRequest request, JwtPrincipal principal) {
        validateBookingDates(request.checkInDate(), request.checkOutDate());

        // Fetch authoritative hotel & room details outside DB lock to avoid holding locks during HTTP calls.
        HotelDetails hotel = hotelServiceClient.getHotelById(request.hotelId());
        if (!"APPROVED".equalsIgnoreCase(hotel.approvalStatus())) {
            throw new IllegalArgumentException("Bookings are only allowed for approved hotels");
        }

        RoomDetails room = roomServiceClient.getRoomById(request.roomId());
        if (!room.active()) {
            throw new BookingConflictException("This room is currently unavailable for booking");
        }
        if (!room.hotelId().equals(hotel.id())) {
            throw new IllegalArgumentException("The selected room does not belong to the selected hotel");
        }
        if (request.guests() > room.capacity()) {
            throw new IllegalArgumentException(
                    "Selected room supports up to " + room.capacity() + " guest(s)"
            );
        }

        long nights = ChronoUnit.DAYS.between(request.checkInDate(), request.checkOutDate());
        // Always calculate amount on the server from room-service price; never trust frontend prices.
        BigDecimal pricePerNight = room.pricePerNight();
        BigDecimal totalAmount = pricePerNight.multiply(BigDecimal.valueOf(nights));

        ReentrantLock lock = roomLocks.computeIfAbsent(room.id(), k -> new ReentrantLock());
        lock.lock();
        try {
            Booking saved = transactionTemplate.execute(status -> {
                ensureAndLockRoom(room.id());

                boolean overlaps = bookingRepository.existsOverlappingBooking(
                        room.id(), request.checkInDate(), request.checkOutDate()
                );
                if (overlaps) {
                    throw new BookingConflictException(
                            "This room is already booked for the selected dates. Please choose different dates or another room."
                    );
                }

                Booking booking = new Booking();
                booking.setBookingReference(generateReference());
                booking.setCustomerId(principal.userId());
                booking.setCustomerEmail(principal.email());
                booking.setHotelId(hotel.id());
                booking.setHotelName(hotel.name());
                booking.setHotelCity(hotel.city());
                booking.setHotelManagerId(hotel.managerId());
                booking.setRoomId(room.id());
                booking.setRoomNumber(room.roomNumber());
                booking.setRoomCategory(room.category());
                booking.setCheckInDate(request.checkInDate());
                booking.setCheckOutDate(request.checkOutDate());
                booking.setGuests(request.guests());
                booking.setNights((int) nights);
                booking.setPricePerNight(pricePerNight);
                booking.setTotalAmount(totalAmount);
                booking.setStatus(BookingStatus.CONFIRMED);
                booking.setSpecialRequests(trimToNull(request.specialRequests()));
                return bookingRepository.save(booking);
            });
            return BookingResponse.from(saved);
        } finally {
            lock.unlock();
        }
    }

    private void ensureAndLockRoom(Long roomId) {
        if (lockRepository.findByRoomIdForUpdate(roomId).isEmpty()) {
            lockRepository.saveAndFlush(new RoomBookingLock(roomId));
            lockRepository.findByRoomIdForUpdate(roomId);
        }
    }

    @Transactional(readOnly = true)
    public List<Long> getUnavailableRoomIds(Long hotelId, LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException("Check-out date must be after check-in date");
        }
        return bookingRepository.findUnavailableRoomIds(hotelId, checkIn, checkOut);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings(JwtPrincipal principal) {
        return bookingRepository.findByCustomerIdOrderByCreatedAtDesc(principal.userId())
                .stream().map(BookingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingById(Long id, JwtPrincipal principal) {
        Booking booking = findBookingOrThrow(id);
        verifyCanViewBooking(booking, principal);
        return BookingResponse.from(booking);
    }

    @Transactional
    public BookingResponse cancelBooking(Long id, JwtPrincipal principal) {
        Booking booking = findBookingOrThrow(id);
        verifyCanCancelBooking(booking, principal);

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BookingConflictException("Booking is already cancelled");
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BookingConflictException(
                    "Only confirmed bookings can be cancelled. Current status: " + booking.getStatus()
            );
        }

        booking.setStatus(BookingStatus.CANCELLED);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getHotelBookings(Long hotelId, JwtPrincipal principal) {
        HotelDetails hotel = hotelServiceClient.getHotelById(hotelId);
        if (!"ADMIN".equals(principal.role()) && !hotel.managerId().equals(principal.userId())) {
            throw new AccessDeniedException("You do not have permission to view reservations for this hotel");
        }
        return bookingRepository.findByHotelIdOrderByCheckInDateAsc(hotelId)
                .stream().map(BookingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getManagerBookings(JwtPrincipal principal) {
        if ("ADMIN".equals(principal.role())) {
            return bookingRepository.findAllByOrderByCreatedAtDesc()
                    .stream().map(BookingResponse::from).toList();
        }
        return bookingRepository.findByHotelManagerIdOrderByCheckInDateAsc(principal.userId())
                .stream().map(BookingResponse::from).toList();
    }

    @Transactional
    public BookingResponse checkIn(Long id, JwtPrincipal principal) {
        Booking booking = findBookingOrThrow(id);
        verifyHotelManagerOrAdmin(booking, principal);
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BookingConflictException(
                    "Only confirmed bookings can be checked in. Current status: " + booking.getStatus()
            );
        }
        booking.setStatus(BookingStatus.CHECKED_IN);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    @Transactional
    public BookingResponse checkOut(Long id, JwtPrincipal principal) {
        Booking booking = findBookingOrThrow(id);
        verifyHotelManagerOrAdmin(booking, principal);
        if (booking.getStatus() != BookingStatus.CHECKED_IN) {
            throw new BookingConflictException(
                    "Only checked-in bookings can be checked out. Current status: " + booking.getStatus()
            );
        }
        booking.setStatus(BookingStatus.CHECKED_OUT);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> listAllBookingsForAdmin(BookingStatus status) {
        List<Booking> list = status == null
                ? bookingRepository.findAllByOrderByCreatedAtDesc()
                : bookingRepository.findByStatusOrderByCreatedAtDesc(status);
        return list.stream().map(BookingResponse::from).toList();
    }

    private void validateBookingDates(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            throw new IllegalArgumentException("Check-in and check-out dates are required");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Check-in date cannot be in the past");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException("Check-out date must be after check-in date");
        }
    }

    private Booking findBookingOrThrow(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));
    }

    private void verifyCanViewBooking(Booking booking, JwtPrincipal principal) {
        boolean isAdmin = "ADMIN".equals(principal.role());
        boolean isCustomerOwner = booking.getCustomerId().equals(principal.userId());
        boolean isHotelManager = "MANAGER".equals(principal.role())
                && booking.getHotelManagerId().equals(principal.userId());
        if (!isAdmin && !isCustomerOwner && !isHotelManager) {
            throw new AccessDeniedException("You do not have permission to view this booking");
        }
    }

    private void verifyCanCancelBooking(Booking booking, JwtPrincipal principal) {
        verifyCanViewBooking(booking, principal);
    }

    private void verifyHotelManagerOrAdmin(Booking booking, JwtPrincipal principal) {
        boolean isAdmin = "ADMIN".equals(principal.role());
        boolean isHotelManager = "MANAGER".equals(principal.role())
                && booking.getHotelManagerId().equals(principal.userId());
        if (!isAdmin && !isHotelManager) {
            throw new AccessDeniedException("You do not have permission to manage this reservation");
        }
    }

    private String generateReference() {
        return "SP-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    private String trimToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
