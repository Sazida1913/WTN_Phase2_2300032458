package com.staypulse.bookingservice.client;

import com.staypulse.bookingservice.exception.ResourceNotFoundException;
import com.staypulse.bookingservice.exception.UpstreamServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class RoomServiceClient {

    private final RestClient restClient;

    public RoomServiceClient(@Value("${app.services.room-url:http://localhost:8083}") String roomUrl) {
        this.restClient = RestClient.builder().baseUrl(roomUrl).build();
    }

    public RoomDetails getRoomById(Long roomId) {
        try {
            RoomDetails room = restClient.get()
                    .uri("/api/rooms/{id}", roomId)
                    .retrieve()
                    .body(RoomDetails.class);
            if (room == null) {
                throw new ResourceNotFoundException("Room not found with id: " + roomId);
            }
            return room;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException("Room not found with id: " + roomId);
        } catch (RestClientException ex) {
            throw new UpstreamServiceException("Room service is temporarily unavailable");
        }
    }
}
