package com.staypulse.roomservice.controller;

import com.staypulse.roomservice.dto.RoomAvailabilityToggleRequest;
import com.staypulse.roomservice.dto.RoomRequest;
import com.staypulse.roomservice.dto.RoomResponse;
import com.staypulse.roomservice.security.JwtPrincipal;
import com.staypulse.roomservice.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping("/test")
    public Map<String, String> test() {
        return Map.of("service", "room-service", "status", "UP");
    }

    @GetMapping("/hotel/{hotelId}")
    public ResponseEntity<List<RoomResponse>> getRoomsByHotel(
            @PathVariable Long hotelId,
            @RequestParam(defaultValue = "false") boolean includeInactive,
            Authentication authentication,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        JwtPrincipal principal = (authentication != null && authentication.getPrincipal() instanceof JwtPrincipal p)
                ? p
                : null;
        return ResponseEntity.ok(
                roomService.getRoomsByHotel(hotelId, includeInactive, principal, authHeader)
        );
    }

    @GetMapping("/hotel/{hotelId}/available")
    public ResponseEntity<List<RoomResponse>> getAvailableRooms(
            @PathVariable Long hotelId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
            @RequestParam(defaultValue = "1") int guests) {
        return ResponseEntity.ok(roomService.findAvailableRooms(hotelId, checkIn, checkOut, guests));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoomResponse> getRoomById(@PathVariable Long id) {
        return ResponseEntity.ok(roomService.getRoomById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<RoomResponse> addRoom(
            @Valid @RequestBody RoomRequest request,
            Authentication authentication,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roomService.addRoom(request, principal, authHeader));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<RoomResponse> updateRoom(
            @PathVariable Long id,
            @Valid @RequestBody RoomRequest request,
            Authentication authentication,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(roomService.updateRoom(id, request, principal, authHeader));
    }

    @PatchMapping("/{id}/availability")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<RoomResponse> toggleAvailability(
            @PathVariable Long id,
            @Valid @RequestBody RoomAvailabilityToggleRequest request,
            Authentication authentication,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(
                roomService.toggleAvailability(id, request.active(), principal, authHeader)
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<Void> deleteRoom(
            @PathVariable Long id,
            Authentication authentication,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        roomService.deleteRoom(id, principal, authHeader);
        return ResponseEntity.noContent().build();
    }
}
