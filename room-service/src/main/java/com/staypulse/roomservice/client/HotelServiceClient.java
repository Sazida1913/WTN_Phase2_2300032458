package com.staypulse.roomservice.client;

import com.staypulse.roomservice.exception.ResourceNotFoundException;
import com.staypulse.roomservice.exception.UpstreamServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Collections;
import java.util.List;

@Component
public class HotelServiceClient {

    private final RestClient restClient;

    public HotelServiceClient(@Value("${app.services.hotel-url:http://localhost:8082}") String hotelUrl) {
        this.restClient = RestClient.builder().baseUrl(hotelUrl).build();
    }

    public HotelSummary getHotelById(Long hotelId, String bearerTokenHeader) {
        try {
            RestClient.RequestHeadersSpec<?> spec = restClient.get()
                    .uri("/api/hotels/{id}", hotelId);
            if (bearerTokenHeader != null && !bearerTokenHeader.isBlank()) {
                spec = spec.header(HttpHeaders.AUTHORIZATION, bearerTokenHeader);
            }
            HotelSummary summary = spec.retrieve().body(HotelSummary.class);
            if (summary == null) {
                throw new ResourceNotFoundException("Hotel not found with id: " + hotelId);
            }
            return summary;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException("Hotel not found with id: " + hotelId);
        } catch (RestClientException ex) {
            throw new UpstreamServiceException("Hotel service is temporarily unavailable");
        }
    }

    public List<HotelSummary> getAllApprovedHotels() {
        try {
            List<HotelSummary> list = restClient.get()
                    .uri("/api/hotels")
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return list == null ? Collections.emptyList() : list;
        } catch (RestClientException ex) {
            return Collections.emptyList();
        }
    }
}
