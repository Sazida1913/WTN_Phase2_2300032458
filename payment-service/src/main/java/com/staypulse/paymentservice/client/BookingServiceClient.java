package com.staypulse.paymentservice.client;

import com.staypulse.paymentservice.exception.ResourceNotFoundException;
import com.staypulse.paymentservice.exception.UpstreamServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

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

    public BookingSummary getBookingById(Long bookingId, String authHeader) {
        try {
            RestClient.RequestHeadersSpec<?> spec = restClient.get()
                    .uri("/api/bookings/{id}", bookingId);
            if (authHeader != null && !authHeader.isBlank()) {
                spec = spec.header(HttpHeaders.AUTHORIZATION, authHeader);
            }
            BookingSummary booking = spec.retrieve().body(BookingSummary.class);
            if (booking == null) {
                throw new ResourceNotFoundException("Booking not found with id: " + bookingId);
            }
            return booking;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException("Booking not found with id: " + bookingId);
        } catch (RestClientException ex) {
            throw new UpstreamServiceException("Booking service is temporarily unavailable");
        }
    }

    public void notifyPaymentCompleted(Long bookingId, String paymentReference) {
        try {
            restClient.post()
                    .uri("/api/bookings/internal/{id}/confirm-payment", bookingId)
                    .header("X-Internal-Service-Key", internalServiceKey)
                    .body(Map.of("paymentReference", paymentReference))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            throw new UpstreamServiceException(
                    "Payment verified, but failed to sync status with BookingService. Retry reconciliation."
            );
        }
    }

    public void notifyRefundCompleted(Long bookingId, String paymentReference) {
        try {
            restClient.post()
                    .uri("/api/bookings/internal/{id}/mark-refunded", bookingId)
                    .header("X-Internal-Service-Key", internalServiceKey)
                    .body(Map.of("paymentReference", paymentReference))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            throw new UpstreamServiceException("Refund recorded, but failed to sync with BookingService.");
        }
    }
}
