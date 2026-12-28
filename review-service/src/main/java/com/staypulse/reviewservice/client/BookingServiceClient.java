package com.staypulse.reviewservice.client;

import com.staypulse.reviewservice.exception.ResourceNotFoundException;
import com.staypulse.reviewservice.exception.UpstreamServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class BookingServiceClient {
    private final RestClient restClient;

    public BookingServiceClient(@Value("${app.services.booking-url:http://localhost:8084}") String url) {
        this.restClient = RestClient.builder().baseUrl(url).build();
    }

    public BookingEligibilitySummary getBooking(Long bookingId, String authHeader) {
        try {
            BookingEligibilitySummary summary = restClient.get()
                    .uri("/api/bookings/{id}", bookingId)
                    .header(HttpHeaders.AUTHORIZATION, authHeader)
                    .retrieve()
                    .body(BookingEligibilitySummary.class);
            if (summary == null) throw new ResourceNotFoundException("Booking not found");
            return summary;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException("Booking not found with id: " + bookingId);
        } catch (RestClientException ex) {
            throw new UpstreamServiceException("Booking service is temporarily unavailable");
        }
    }
}
