package com.staypulse.roomservice.config;

import com.staypulse.roomservice.client.HotelServiceClient;
import com.staypulse.roomservice.client.HotelSummary;
import com.staypulse.roomservice.service.RoomService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Ensures every approved StayPulse catalog hotel has real room inventory in staypulse_room on startup.
 * Idempotent: skips hotels that already have rooms and skips manager-owned hotels.
 */
@Component
public class RoomCatalogSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(RoomCatalogSeeder.class);

    private final HotelServiceClient hotelServiceClient;
    private final RoomService roomService;

    public RoomCatalogSeeder(HotelServiceClient hotelServiceClient, RoomService roomService) {
        this.hotelServiceClient = hotelServiceClient;
        this.roomService = roomService;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<HotelSummary> hotels = hotelServiceClient.getAllApprovedHotels();
        int seededHotels = 0;
        for (HotelSummary hotel : hotels) {
            if (hotel.managerId() != null && hotel.managerId() == 0L) {
                var rooms = roomService.provisionStandardInventory(hotel);
                if (!rooms.isEmpty()) seededHotels++;
            }
        }
        if (seededHotels > 0) {
            log.info("Ensured room inventory in staypulse_room for {} StayPulse catalog hotel(s)", seededHotels);
        }
    }
}
