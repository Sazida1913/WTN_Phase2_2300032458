package com.staypulse.hotelservice.controller;

import com.staypulse.hotelservice.config.SecurityConfig;
import com.staypulse.hotelservice.entity.ApprovalStatus;
import com.staypulse.hotelservice.entity.Hotel;
import com.staypulse.hotelservice.exception.GlobalExceptionHandler;
import com.staypulse.hotelservice.repository.HotelRepository;
import com.staypulse.hotelservice.security.JwtAuthenticationFilter;
import com.staypulse.hotelservice.security.JwtService;
import com.staypulse.hotelservice.security.RestAccessDeniedHandler;
import com.staypulse.hotelservice.security.RestAuthenticationEntryPoint;
import com.staypulse.hotelservice.service.ExternalHotelSearchService;
import com.staypulse.hotelservice.service.HotelService;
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
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = HotelController.class)
@Import({
        SecurityConfig.class,
        HotelService.class,
        JwtService.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
@TestPropertySource(properties = {
        "app.jwt.secret=hotel-service-integration-test-secret-key-minimum-32-bytes!",
        "app.cors.allowed-origins=http://localhost:5173"
})
class HotelSecurityIntegrationTest {

    private static final String SECRET = "hotel-service-integration-test-secret-key-minimum-32-bytes!";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HotelRepository hotelRepository;

    @MockitoBean
    private ExternalHotelSearchService externalHotelSearchService;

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

    private Hotel sampleHotel(Long id, Long managerId, ApprovalStatus status) {
        Hotel h = new Hotel();
        h.setId(id);
        h.setName("Taj Pulse");
        h.setCity("Hyderabad");
        h.setAddress("Banjara Hills");
        h.setStartingPrice(BigDecimal.valueOf(4500));
        h.setRating(BigDecimal.valueOf(4.6));
        h.setManagerId(managerId);
        h.setManagerEmail("mgr@staypulse.com");
        h.setApprovalStatus(status);
        return h;
    }

    @Test
    void publicCanSearchApprovedHotels() throws Exception {
        when(hotelRepository.searchHotels(any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(sampleHotel(1L, 10L, ApprovalStatus.APPROVED)));

        mockMvc.perform(get("/api/hotels?city=Hyderabad"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Taj Pulse"))
                .andExpect(jsonPath("$[0].approvalStatus").value("APPROVED"));
    }

    @Test
    void createHotelRequiresManagerOrAdminRole() throws Exception {
        String body = """
                {
                  "name": "New Hotel",
                  "city": "Chennai",
                  "address": "10 Marina Rd",
                  "startingPrice": 3200,
                  "rating": 4.2
                }
                """;

        mockMvc.perform(post("/api/hotels").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/hotels")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(5L, "cust@staypulse.com", "CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        when(hotelRepository.save(any(Hotel.class))).thenAnswer(inv -> {
            Hotel h = inv.getArgument(0);
            h.setId(77L);
            return h;
        });

        mockMvc.perform(post("/api/hotels")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(10L, "mgr@staypulse.com", "MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.approvalStatus").value("PENDING"))
                .andExpect(jsonPath("$.managerId").value(10));
    }

    @Test
    void managerCannotModifyAnotherManagersHotel() throws Exception {
        when(hotelRepository.findById(1L)).thenReturn(Optional.of(sampleHotel(1L, 10L, ApprovalStatus.APPROVED)));

        String body = """
                {
                  "name": "Hijacked",
                  "city": "Chennai",
                  "address": "10 Marina Rd",
                  "startingPrice": 3200
                }
                """;

        mockMvc.perform(put("/api/hotels/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(20L, "other@staypulse.com", "MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminApprovalRestrictedToAdminRole() throws Exception {
        when(hotelRepository.findById(1L)).thenReturn(Optional.of(sampleHotel(1L, 10L, ApprovalStatus.PENDING)));
        when(hotelRepository.save(any(Hotel.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(patch("/api/admin/hotels/1/approval")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(10L, "mgr@staypulse.com", "MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "APPROVED" }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/admin/hotels/1/approval")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(1L, "admin@staypulse.com", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "APPROVED" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvalStatus").value("APPROVED"));
    }

    @Test
    void invalidHotelPayloadReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/hotels")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(10L, "mgr@staypulse.com", "MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "city": "",
                                  "address": "",
                                  "startingPrice": -100
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.city").exists())
                .andExpect(jsonPath("$.fieldErrors.startingPrice").exists());
    }
}
