package com.staypulse.roomservice.controller;

import com.staypulse.roomservice.client.BookingServiceClient;
import com.staypulse.roomservice.client.HotelServiceClient;
import com.staypulse.roomservice.client.HotelSummary;
import com.staypulse.roomservice.config.SecurityConfig;
import com.staypulse.roomservice.entity.Room;
import com.staypulse.roomservice.entity.RoomCategory;
import com.staypulse.roomservice.exception.GlobalExceptionHandler;
import com.staypulse.roomservice.repository.RoomRepository;
import com.staypulse.roomservice.security.JwtAuthenticationFilter;
import com.staypulse.roomservice.security.JwtService;
import com.staypulse.roomservice.security.RestAccessDeniedHandler;
import com.staypulse.roomservice.security.RestAuthenticationEntryPoint;
import com.staypulse.roomservice.service.RoomService;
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

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = RoomController.class)
@Import({
        SecurityConfig.class,
        RoomService.class,
        JwtService.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
@TestPropertySource(properties = {
        "app.jwt.secret=room-service-integration-test-secret-key-minimum-32-bytes!",
        "app.internal.service-key=test-internal-key",
        "app.cors.allowed-origins=http://localhost:5173"
})
class RoomSecurityIntegrationTest {

    private static final String SECRET = "room-service-integration-test-secret-key-minimum-32-bytes!";

    @Autowired private MockMvc mockMvc;
    @MockitoBean private RoomRepository roomRepository;
    @MockitoBean private HotelServiceClient hotelServiceClient;
    @MockitoBean private BookingServiceClient bookingServiceClient;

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
    void customerCannotAddRoomButManagerOwnerCan() throws Exception {
        String body = """
                {
                  "hotelId": 1,
                  "roomNumber": "201",
                  "category": "SUITE",
                  "pricePerNight": 6500,
                  "capacity": 3
                }
                """;

        mockMvc.perform(post("/api/rooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(5L, "cust@staypulse.com", "CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        when(hotelServiceClient.getHotelById(eq(1L), any()))
                .thenReturn(new HotelSummary(1L, "Taj", "Hyderabad", 10L, "APPROVED", BigDecimal.valueOf(6500)));
        when(roomRepository.existsByHotelIdAndRoomNumberIgnoreCase(1L, "201")).thenReturn(false);
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> {
            Room r = inv.getArgument(0);
            r.setId(55L);
            return r;
        });

        mockMvc.perform(post("/api/rooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(10L, "mgr@staypulse.com", "MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(55))
                .andExpect(jsonPath("$.category").value("SUITE"));
    }

    @Test
    void availabilityEndpointExcludesBookedRoomsAndRejectsBadDates() throws Exception {
        LocalDate checkIn = LocalDate.now().plusDays(3);
        LocalDate checkOut = LocalDate.now().plusDays(5);

        Room booked = new Room();
        booked.setId(1L);
        booked.setHotelId(1L);
        booked.setRoomNumber("101");
        booked.setCategory(RoomCategory.STANDARD);
        booked.setPricePerNight(BigDecimal.valueOf(2500));
        booked.setCapacity(2);
        booked.setActive(true);

        Room free = new Room();
        free.setId(2L);
        free.setHotelId(1L);
        free.setRoomNumber("102");
        free.setCategory(RoomCategory.DELUXE);
        free.setPricePerNight(BigDecimal.valueOf(4000));
        free.setCapacity(2);
        free.setActive(true);

        when(bookingServiceClient.getUnavailableRoomIds(1L, checkIn, checkOut)).thenReturn(Set.of(1L));
        when(roomRepository.findByHotelIdAndActiveTrueOrderByPricePerNightAsc(1L)).thenReturn(List.of(booked, free));

        mockMvc.perform(get("/api/rooms/hotel/1/available")
                        .param("checkIn", checkIn.toString())
                        .param("checkOut", checkOut.toString())
                        .param("guests", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(2));

        mockMvc.perform(get("/api/rooms/hotel/1/available")
                        .param("checkIn", checkOut.toString())
                        .param("checkOut", checkIn.toString())
                        .param("guests", "2"))
                .andExpect(status().isBadRequest());
    }

    private static Long eq(Long v) {
        return org.mockito.ArgumentMatchers.eq(v);
    }
}
