package com.staypulse.roomservice.client;

import com.staypulse.roomservice.exception.UpstreamServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.LocalDate;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class BookingServiceClient {

    private final RestClient restClient;
    private final String internalServiceKey;

    public BookingServiceClient(
            @Value("${app.services.booking-url:http://localhost:8084}") String bookingUrl,
            @Value("${app.internal.service-key}") String internalServiceKey) {
        if (internalServiceKey == null || internalServiceKey.isBlank()) {
            throw new IllegalStateException("INTERNAL_SERVICE_KEY must be configured.");
        }
        this.restClient = RestClient.builder().baseUrl(bookingUrl).build();
        this.internalServiceKey = internalServiceKey;
    }

    public Set<Long> getUnavailableRoomIds(Long hotelId, LocalDate checkIn, LocalDate checkOut) {
        try {
            List<Long> ids = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/bookings/internal/unavailable-rooms")
                            .queryParam("hotelId", hotelId)
                            .queryParam("checkIn", checkIn)
                            .queryParam("checkOut", checkOut)
                            .build())
                    .header("X-Internal-Service-Key", internalServiceKey)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return ids == null ? Collections.emptySet() : new HashSet<>(ids);
        } catch (RestClientException ex) {
            throw new UpstreamServiceException(
                    "Booking service is unavailable. Cannot verify date availability right now."
            );
        }
    }
}
