package com.staypulse.hotelservice.config;

import com.staypulse.hotelservice.entity.ApprovalStatus;
import com.staypulse.hotelservice.entity.Hotel;
import com.staypulse.hotelservice.repository.HotelRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Seeds real, approved Indian hotels into staypulse_hotel ONLY when the table is empty.
 * Idempotent: never modifies or deletes existing user/manager hotels.
 */
@Component
public class HotelCatalogSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(HotelCatalogSeeder.class);
    public static final long CATALOG_MANAGER_ID = 0L;
    public static final String CATALOG_MANAGER_EMAIL = "catalog@staypulse.com";

    private final HotelRepository hotelRepository;

    public HotelCatalogSeeder(HotelRepository hotelRepository) {
        this.hotelRepository = hotelRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (hotelRepository.count() > 0) {
            return;
        }

        List<Hotel> defaults = List.of(
                createHotel(
                        "Novotel Vijayawada Varun",
                        "Contemporary 5-star business and leisure hotel near Ramavarappadu Junction with rooftop pool, spa, and multiple dining venues.",
                        "Vijayawada", "Bharathi Nagar 100 Feet Road, Near Ramavarappadu Junction, 520008",
                        "Andhra Pradesh", "WiFi, Pool, Spa, Gym, Restaurant, Parking, AC",
                        "4.6", "5500"
                ),
                createHotel(
                        "Hotel DV Manor",
                        "Well-known upscale city hotel in central Vijayawada featuring spacious rooms, banquet facilities, and in-house dining.",
                        "Vijayawada", "M.G. Road, Labbipet, Vijayawada, 520010",
                        "Andhra Pradesh", "WiFi, Restaurant, Parking, AC, Gym, Room Service",
                        "4.3", "3800"
                ),
                createHotel(
                        "The Eden Park Boutique Hotel",
                        "Modern boutique stay opposite Loyola College offering comfortable rooms, high-speed WiFi, and complimentary breakfast.",
                        "Vijayawada", "54-16-8/29, Opp. Loyola College, Venkateswara Nagar, 520008",
                        "Andhra Pradesh", "WiFi, AC, Breakfast, Parking, Restaurant",
                        "4.1", "2600"
                ),
                createHotel(
                        "Taj Krishna",
                        "Iconic luxury hotel overlooking Banjara Hills with landscaped gardens, fine dining, outdoor pool, and Jiva spa.",
                        "Hyderabad", "Road No. 1, Banjara Hills, Hyderabad, 500034",
                        "Telangana", "WiFi, Pool, Spa, Gym, Restaurant, Parking, AC",
                        "4.7", "8200"
                ),
                createHotel(
                        "ITC Kohenur",
                        "Premium LEED Platinum hotel in HITEC City offering panoramic lake views, signature cuisine, and wellness amenities.",
                        "Hyderabad", "Plot No. 5, Hyderabad Knowledge City, Madhapur, 500081",
                        "Telangana", "WiFi, Pool, Spa, Gym, Restaurant, Bar, Parking",
                        "4.8", "9500"
                ),
                createHotel(
                        "The Leela Palace Bengaluru",
                        "Grand palace-style luxury hotel surrounded by lush gardens on Old Airport Road with award-winning restaurants.",
                        "Bangalore", "23 HAL Old Airport Road, Bengaluru, 560008",
                        "Karnataka", "WiFi, Pool, Spa, Gym, Restaurant, Parking, Breakfast",
                        "4.8", "11000"
                ),
                createHotel(
                        "ITC Grand Chola",
                        "Monumental Chola-inspired luxury hotel in Guindy featuring grand suites, pools, spa, and curated dining experiences.",
                        "Chennai", "63 Mount Road, Guindy, Chennai, 600032",
                        "Tamil Nadu", "WiFi, Pool, Spa, Gym, Restaurant, Bar, Parking",
                        "4.7", "8900"
                ),
                createHotel(
                        "The Oberoi Mumbai",
                        "Refined seafront hotel at Nariman Point with sweeping views of the Arabian Sea and Marine Drive.",
                        "Mumbai", "Nariman Point, Mumbai, 400021",
                        "Maharashtra", "WiFi, Pool, Spa, Gym, Restaurant, AC, Parking",
                        "4.9", "14500"
                )
        );

        hotelRepository.saveAll(defaults);
        log.info("Seeded {} initial approved StayPulse catalog hotels into staypulse_hotel", defaults.size());
    }

    private Hotel createHotel(
            String name, String description, String city, String address,
            String state, String amenities, String rating, String startingPrice) {
        Hotel h = new Hotel();
        h.setName(name);
        h.setDescription(description);
        h.setCity(city);
        h.setAddress(address);
        h.setState(state);
        h.setCountry("India");
        h.setAmenities(amenities);
        h.setRating(new BigDecimal(rating));
        h.setStartingPrice(new BigDecimal(startingPrice));
        h.setManagerId(CATALOG_MANAGER_ID);
        h.setManagerEmail(CATALOG_MANAGER_EMAIL);
        h.setApprovalStatus(ApprovalStatus.APPROVED);
        return h;
    }
}
