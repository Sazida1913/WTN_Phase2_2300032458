package com.staypulse.bookingservice.controller;

import com.staypulse.bookingservice.client.HotelDetails;
import com.staypulse.bookingservice.client.HotelServiceClient;
import com.staypulse.bookingservice.client.RoomDetails;
import com.staypulse.bookingservice.client.RoomServiceClient;
import com.staypulse.bookingservice.config.SecurityConfig;
import com.staypulse.bookingservice.entity.Booking;
import com.staypulse.bookingservice.entity.RoomBookingLock;
import com.staypulse.bookingservice.exception.GlobalExceptionHandler;
import com.staypulse.bookingservice.repository.BookingRepository;
import com.staypulse.bookingservice.repository.RoomBookingLockRepository;
import com.staypulse.bookingservice.security.JwtAuthenticationFilter;
import com.staypulse.bookingservice.security.JwtService;
import com.staypulse.bookingservice.security.RestAccessDeniedHandler;
import com.staypulse.bookingservice.security.RestAuthenticationEntryPoint;
import com.staypulse.bookingservice.service.BookingService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = BookingController.class)
@Import({
        SecurityConfig.class,
        BookingService.class,
        JwtService.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
@TestPropertySource(properties = {
        "app.jwt.secret=booking-service-integration-test-secret-key-min-32-bytes!",
        "app.internal.service-key=test-internal-key",
        "app.cors.allowed-origins=http://localhost:5173"
})
class BookingSecurityIntegrationTest {

    private static final String SECRET = "booking-service-integration-test-secret-key-min-32-bytes!";

    @Autowired private MockMvc mockMvc;
    @MockitoBean private BookingRepository bookingRepository;
    @MockitoBean private RoomBookingLockRepository lockRepository;
    @MockitoBean private HotelServiceClient hotelServiceClient;
    @MockitoBean private RoomServiceClient roomServiceClient;
    @MockitoBean private PlatformTransactionManager transactionManager;

    private String token(Long uid, String email, String role) {
        return Jwts.builder()
                .setSubject(email)
                .claim("uid", uid)
                .claim("role", role)
                .setIssuedAt(Date.from(Instant.now()))
                .setExpiration(Date.from(Instant.now().plusSeconds(3600)))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();
    }

    @Test
    void createBookingIgnoresClientSuppliedPriceAndRequiresAuth() throws Exception {
        LocalDate checkIn = LocalDate.now().plusDays(4);
        LocalDate checkOut = LocalDate.now().plusDays(6); // 2 nights

        String payload = """
                {
                  "hotelId": 1,
                  "roomId": 100,
                  "checkInDate": "%s",
                  "checkOutDate": "%s",
                  "guests": 2,
                  "totalAmount": 1,
                  "pricePerNight": 1
                }
                """.formatted(checkIn, checkOut);

        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isUnauthorized());

        when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(hotelServiceClient.getHotelById(1L))
                .thenReturn(new HotelDetails(1L, "Taj Pulse", "Hyderabad", 10L, "APPROVED"));
        when(roomServiceClient.getRoomById(100L))
                .thenReturn(new RoomDetails(100L, 1L, "101", "DELUXE", BigDecimal.valueOf(5000), 2, true));
        when(lockRepository.findByRoomIdForUpdate(100L))
                .thenReturn(Optional.of(new RoomBookingLock(100L)));
        when(bookingRepository.existsOverlappingBooking(100L, checkIn, checkOut)).thenReturn(false);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setId(88L);
            return b;
        });

        mockMvc.perform(post("/api/bookings")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(5L, "cust@staypulse.com", "CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(10000))
                .andExpect(jsonPath("$.pricePerNight").value(5000))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void internalUnavailableRoomsEndpointRequiresInternalKey() throws Exception {
        LocalDate checkIn = LocalDate.now().plusDays(4);
        LocalDate checkOut = LocalDate.now().plusDays(6);
        when(bookingRepository.findUnavailableRoomIds(1L, checkIn, checkOut)).thenReturn(List.of(100L));

        mockMvc.perform(get("/api/bookings/internal/unavailable-rooms")
                        .param("hotelId", "1")
                        .param("checkIn", checkIn.toString())
                        .param("checkOut", checkOut.toString()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/bookings/internal/unavailable-rooms")
                        .header("X-Internal-Service-Key", "test-internal-key")
                        .param("hotelId", "1")
                        .param("checkIn", checkIn.toString())
                        .param("checkOut", checkOut.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value(100));
    }

    @Test
    void adminBookingsRestrictedToAdminRole() throws Exception {
        when(bookingRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of());

        mockMvc.perform(get("/api/admin/bookings")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(10L, "mgr@staypulse.com", "MANAGER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/bookings")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(1L, "admin@staypulse.com", "ADMIN")))
                .andExpect(status().isOk());
    }
}
