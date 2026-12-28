package com.staypulse.bookingservice.client;

import com.staypulse.bookingservice.exception.ResourceNotFoundException;
import com.staypulse.bookingservice.exception.UpstreamServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class HotelServiceClient {

    private final RestClient restClient;

    public HotelServiceClient(@Value("${app.services.hotel-url:http://localhost:8082}") String hotelUrl) {
        this.restClient = RestClient.builder().baseUrl(hotelUrl).build();
    }

    public HotelDetails getHotelById(Long hotelId) {
        try {
            HotelDetails hotel = restClient.get()
                    .uri("/api/hotels/{id}", hotelId)
                    .retrieve()
                    .body(HotelDetails.class);
            if (hotel == null) {
                throw new ResourceNotFoundException("Hotel not found with id: " + hotelId);
            }
            return hotel;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException("Hotel not found with id: " + hotelId);
        } catch (RestClientException ex) {
            throw new UpstreamServiceException("Hotel service is temporarily unavailable");
        }
    }
}
