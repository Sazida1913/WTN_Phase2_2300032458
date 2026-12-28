package com.staypulse.bookingservice.controller;

import com.staypulse.bookingservice.dto.BookingResponse;
import com.staypulse.bookingservice.dto.CreateBookingRequest;
import com.staypulse.bookingservice.entity.BookingStatus;
import com.staypulse.bookingservice.security.JwtPrincipal;
import com.staypulse.bookingservice.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
public class BookingController {

    private final BookingService bookingService;
    private final byte[] internalServiceKeyBytes;

    public BookingController(
            BookingService bookingService,
            @Value("${app.internal.service-key}") String internalServiceKey) {
        if (internalServiceKey == null || internalServiceKey.isBlank()) {
            throw new IllegalStateException("INTERNAL_SERVICE_KEY must be configured.");
        }
        this.bookingService = bookingService;
        this.internalServiceKeyBytes = internalServiceKey.getBytes(StandardCharsets.UTF_8);
    }

    @GetMapping("/api/bookings/test")
    public Map<String, String> test() {
        return Map.of("service", "booking-service", "status", "UP");
    }

    @GetMapping("/api/bookings/internal/unavailable-rooms")
    public ResponseEntity<List<Long>> getUnavailableRooms(
            @RequestHeader(value = "X-Internal-Service-Key", required = false) String providedKey,
            @RequestParam Long hotelId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut) {
        if (providedKey == null || !MessageDigest.isEqual(
                internalServiceKeyBytes, providedKey.getBytes(StandardCharsets.UTF_8))) {
            throw new AccessDeniedException("Invalid internal service credentials");
        }
        return ResponseEntity.ok(bookingService.getUnavailableRoomIds(hotelId, checkIn, checkOut));
    }

    @PostMapping("/api/bookings")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'MANAGER', 'ADMIN')")
    public ResponseEntity<BookingResponse> createBooking(
            @Valid @RequestBody CreateBookingRequest request,
            Authentication authentication) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookingService.createBooking(request, principal));
    }

    @GetMapping("/api/bookings/my")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'MANAGER', 'ADMIN')")
    public ResponseEntity<List<BookingResponse>> getMyBookings(Authentication authentication) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(bookingService.getMyBookings(principal));
    }

    @GetMapping("/api/bookings/manager")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<List<BookingResponse>> getManagerBookings(Authentication authentication) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(bookingService.getManagerBookings(principal));
    }

    @GetMapping("/api/bookings/hotel/{hotelId}")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<List<BookingResponse>> getHotelBookings(
            @PathVariable Long hotelId, Authentication authentication) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(bookingService.getHotelBookings(hotelId, principal));
    }

    @GetMapping("/api/bookings/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'MANAGER', 'ADMIN')")
    public ResponseEntity<BookingResponse> getBookingById(
            @PathVariable Long id, Authentication authentication) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(bookingService.getBookingById(id, principal));
    }

    @PatchMapping("/api/bookings/{id}/cancel")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'MANAGER', 'ADMIN')")
    public ResponseEntity<BookingResponse> cancelBooking(
            @PathVariable Long id, Authentication authentication) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(bookingService.cancelBooking(id, principal));
    }

    @PatchMapping("/api/bookings/{id}/check-in")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<BookingResponse> checkIn(
            @PathVariable Long id, Authentication authentication) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(bookingService.checkIn(id, principal));
    }

    @PatchMapping("/api/bookings/{id}/check-out")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<BookingResponse> checkOut(
            @PathVariable Long id, Authentication authentication) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(bookingService.checkOut(id, principal));
    }

    @GetMapping("/api/admin/bookings")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<BookingResponse>> listAllBookings(
            @RequestParam(required = false) BookingStatus status) {
        return ResponseEntity.ok(bookingService.listAllBookingsForAdmin(status));
    }
}
