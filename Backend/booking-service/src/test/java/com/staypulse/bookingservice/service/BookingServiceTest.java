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
import com.staypulse.bookingservice.repository.BookingRepository;
import com.staypulse.bookingservice.repository.RoomBookingLockRepository;
import com.staypulse.bookingservice.security.JwtPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private RoomBookingLockRepository lockRepository;
    @Mock private HotelServiceClient hotelServiceClient;
    @Mock private RoomServiceClient roomServiceClient;
    @Mock private PlatformTransactionManager transactionManager;

    private BookingService bookingService;
    private JwtPrincipal customer;
    private JwtPrincipal otherCustomer;
    private JwtPrincipal manager;
    private JwtPrincipal admin;

    @BeforeEach
    void setUp() {
        lenient().when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        bookingService = new BookingService(
                bookingRepository, lockRepository, hotelServiceClient, roomServiceClient, transactionManager
        );
        customer = new JwtPrincipal(5L, "cust@staypulse.com", "CUSTOMER");
        otherCustomer = new JwtPrincipal(6L, "other@staypulse.com", "CUSTOMER");
        manager = new JwtPrincipal(10L, "mgr@staypulse.com", "MANAGER");
        admin = new JwtPrincipal(1L, "admin@staypulse.com", "ADMIN");
    }

    private void stubApprovedHotelAndActiveRoom(BigDecimal pricePerNight, int capacity) {
        when(hotelServiceClient.getHotelById(1L))
                .thenReturn(new HotelDetails(1L, "Taj Pulse", "Hyderabad", 10L, "APPROVED"));
        when(roomServiceClient.getRoomById(100L))
                .thenReturn(new RoomDetails(100L, 1L, "101", "DELUXE", pricePerNight, capacity, true));
        lenient().when(lockRepository.findByRoomIdForUpdate(100L))
                .thenReturn(Optional.of(new RoomBookingLock(100L)));
    }

    @Test
    void calculatesTotalAmountServerSideAndConfirmsBooking() {
        LocalDate checkIn = LocalDate.now().plusDays(5);
        LocalDate checkOut = LocalDate.now().plusDays(8); // 3 nights
        stubApprovedHotelAndActiveRoom(BigDecimal.valueOf(4500), 2);
        when(bookingRepository.existsOverlappingBooking(100L, checkIn, checkOut)).thenReturn(false);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setId(99L);
            return b;
        });

        BookingResponse resp = bookingService.createBooking(
                new CreateBookingRequest(1L, 100L, checkIn, checkOut, 2, "Early check-in"),
                customer
        );

        assertEquals(BookingStatus.CONFIRMED, resp.status());
        assertEquals(3, resp.nights());
        assertEquals(0, BigDecimal.valueOf(4500).compareTo(resp.pricePerNight()));
        assertEquals(0, BigDecimal.valueOf(13500).compareTo(resp.totalAmount()));
        assertTrue(resp.bookingReference().startsWith("SP-"));
    }

    @Test
    void rejectsCheckOutBeforeOrEqualCheckInAndPastCheckIn() {
        LocalDate future = LocalDate.now().plusDays(5);
        assertThrows(IllegalArgumentException.class, () -> bookingService.createBooking(
                new CreateBookingRequest(1L, 100L, future, future, 1, null), customer
        ));
        assertThrows(IllegalArgumentException.class, () -> bookingService.createBooking(
                new CreateBookingRequest(1L, 100L, future, future.minusDays(1), 1, null), customer
        ));
        assertThrows(IllegalArgumentException.class, () -> bookingService.createBooking(
                new CreateBookingRequest(1L, 100L, LocalDate.now().minusDays(1), future, 1, null), customer
        ));
    }

    @Test
    void rejectsOverlappingBookingWithConflict() {
        LocalDate checkIn = LocalDate.now().plusDays(5);
        LocalDate checkOut = LocalDate.now().plusDays(7);
        stubApprovedHotelAndActiveRoom(BigDecimal.valueOf(3000), 2);
        when(bookingRepository.existsOverlappingBooking(100L, checkIn, checkOut)).thenReturn(true);

        assertThrows(BookingConflictException.class, () -> bookingService.createBooking(
                new CreateBookingRequest(1L, 100L, checkIn, checkOut, 2, null), customer
        ));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void serializesConcurrentBookingRequestsForSameRoom() throws Exception {
        LocalDate checkIn = LocalDate.now().plusDays(5);
        LocalDate checkOut = LocalDate.now().plusDays(8);
        stubApprovedHotelAndActiveRoom(BigDecimal.valueOf(4000), 2);

        AtomicBoolean roomBooked = new AtomicBoolean(false);
        when(bookingRepository.existsOverlappingBooking(100L, checkIn, checkOut))
                .thenAnswer(inv -> roomBooked.get());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
            Thread.sleep(30); // simulate DB write latency
            roomBooked.set(true);
            return inv.getArgument(0);
        });

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger conflicts = new AtomicInteger();

        Callable<Void> task = () -> {
            start.await();
            try {
                bookingService.createBooking(
                        new CreateBookingRequest(1L, 100L, checkIn, checkOut, 2, null), customer
                );
                successes.incrementAndGet();
            } catch (BookingConflictException ex) {
                conflicts.incrementAndGet();
            }
            return null;
        };

        Future<Void> f1 = pool.submit(task);
        Future<Void> f2 = pool.submit(task);
        start.countDown();
        f1.get(5, TimeUnit.SECONDS);
        f2.get(5, TimeUnit.SECONDS);
        pool.shutdown();

        assertEquals(1, successes.get(), "Exactly one concurrent booking must succeed");
        assertEquals(1, conflicts.get(), "The overlapping concurrent booking must conflict");
    }

    @Test
    void rejectsGuestsExceedingRoomCapacityAndUnapprovedHotel() {
        LocalDate checkIn = LocalDate.now().plusDays(5);
        LocalDate checkOut = LocalDate.now().plusDays(7);
        stubApprovedHotelAndActiveRoom(BigDecimal.valueOf(3000), 2);

        assertThrows(IllegalArgumentException.class, () -> bookingService.createBooking(
                new CreateBookingRequest(1L, 100L, checkIn, checkOut, 3, null), customer
        ));

        when(hotelServiceClient.getHotelById(1L))
                .thenReturn(new HotelDetails(1L, "Pending Inn", "Goa", 10L, "PENDING"));
        assertThrows(IllegalArgumentException.class, () -> bookingService.createBooking(
                new CreateBookingRequest(1L, 100L, checkIn, checkOut, 1, null), customer
        ));
    }

    @Test
    void enforcesLifecycleAndOwnershipOnCancelCheckInAndCheckOut() {
        Booking b = new Booking();
        b.setId(50L);
        b.setCustomerId(5L);
        b.setHotelManagerId(10L);
        b.setStatus(BookingStatus.CONFIRMED);
        when(bookingRepository.findById(50L)).thenReturn(Optional.of(b));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThrows(AccessDeniedException.class, () -> bookingService.cancelBooking(50L, otherCustomer));
        assertThrows(AccessDeniedException.class, () -> bookingService.checkIn(50L, customer));

        BookingResponse checkedIn = bookingService.checkIn(50L, manager);
        assertEquals(BookingStatus.CHECKED_IN, checkedIn.status());

        assertThrows(BookingConflictException.class, () -> bookingService.cancelBooking(50L, customer));

        BookingResponse checkedOut = bookingService.checkOut(50L, admin);
        assertEquals(BookingStatus.CHECKED_OUT, checkedOut.status());
    }
}
