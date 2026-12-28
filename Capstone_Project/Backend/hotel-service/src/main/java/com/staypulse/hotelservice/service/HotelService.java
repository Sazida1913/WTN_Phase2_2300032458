package com.staypulse.hotelservice.service;

import com.staypulse.hotelservice.config.HotelCatalogSeeder;
import com.staypulse.hotelservice.dto.HotelApprovalRequest;
import com.staypulse.hotelservice.dto.HotelRequest;
import com.staypulse.hotelservice.dto.HotelResponse;
import com.staypulse.hotelservice.dto.OnboardHotelRequest;
import com.staypulse.hotelservice.entity.ApprovalStatus;
import com.staypulse.hotelservice.entity.Hotel;
import com.staypulse.hotelservice.exception.ResourceNotFoundException;
import com.staypulse.hotelservice.repository.HotelRepository;
import com.staypulse.hotelservice.security.JwtPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class HotelService {

    private final HotelRepository hotelRepository;

    public HotelService(HotelRepository hotelRepository) {
        this.hotelRepository = hotelRepository;
    }

    @Transactional(readOnly = true)
    public List<HotelResponse> searchApprovedHotels(
            String city, String name, BigDecimal minPrice, BigDecimal maxPrice, BigDecimal minRating) {
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new IllegalArgumentException("Minimum price cannot exceed maximum price");
        }
        String cityFilter = normalizeFilter(city);
        String nameFilter = normalizeFilter(name);
        return hotelRepository.searchHotels(
                ApprovalStatus.APPROVED, cityFilter, nameFilter, minPrice, maxPrice, minRating
        ).stream().map(HotelResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public HotelResponse getHotelById(Long id, JwtPrincipal principal) {
        Hotel hotel = findHotelOrThrow(id);
        if (hotel.getApprovalStatus() != ApprovalStatus.APPROVED) {
            boolean isAdmin = principal != null && "ADMIN".equals(principal.role());
            boolean isOwner = principal != null && hotel.getManagerId().equals(principal.userId());
            if (!isAdmin && !isOwner) {
                throw new ResourceNotFoundException("Hotel not found");
            }
        }
        return HotelResponse.from(hotel);
    }

    @Transactional
    public HotelResponse registerHotel(HotelRequest request, JwtPrincipal principal) {
        Hotel hotel = new Hotel();
        applyRequest(hotel, request);
        // Ownership is always derived from the verified JWT, never from client payload.
        hotel.setManagerId(principal.userId());
        hotel.setManagerEmail(principal.email());
        hotel.setApprovalStatus(
                "ADMIN".equals(principal.role()) ? ApprovalStatus.APPROVED : ApprovalStatus.PENDING
        );
        hotel.setRejectionReason(null);
        return HotelResponse.from(hotelRepository.save(hotel));
    }

    @Transactional(readOnly = true)
    public List<HotelResponse> getManagerHotels(JwtPrincipal principal) {
        if ("ADMIN".equals(principal.role())) {
            return hotelRepository.findAllByOrderByCreatedAtDesc()
                    .stream().map(HotelResponse::from).toList();
        }
        return hotelRepository.findByManagerIdOrderByCreatedAtDesc(principal.userId())
                .stream().map(HotelResponse::from).toList();
    }

    @Transactional
    public HotelResponse updateHotel(Long id, HotelRequest request, JwtPrincipal principal) {
        Hotel hotel = findHotelOrThrow(id);
        verifyOwnershipOrAdmin(hotel, principal);
        applyRequest(hotel, request);
        if (!"ADMIN".equals(principal.role()) && hotel.getApprovalStatus() == ApprovalStatus.REJECTED) {
            hotel.setApprovalStatus(ApprovalStatus.PENDING);
            hotel.setRejectionReason(null);
        }
        return HotelResponse.from(hotelRepository.save(hotel));
    }

    @Transactional
    public void deleteHotel(Long id, JwtPrincipal principal) {
        Hotel hotel = findHotelOrThrow(id);
        verifyOwnershipOrAdmin(hotel, principal);
        hotelRepository.delete(hotel);
    }

    @Transactional(readOnly = true)
    public List<HotelResponse> listHotelsForAdmin(ApprovalStatus status) {
        List<Hotel> hotels = status == null
                ? hotelRepository.findAllByOrderByCreatedAtDesc()
                : hotelRepository.findByApprovalStatusOrderByCreatedAtDesc(status);
        return hotels.stream().map(HotelResponse::from).toList();
    }

    @Transactional
    public HotelResponse updateApproval(Long id, HotelApprovalRequest request) {
        Hotel hotel = findHotelOrThrow(id);
        hotel.setApprovalStatus(request.status());
        if (request.status() == ApprovalStatus.REJECTED) {
            hotel.setRejectionReason(
                    request.rejectionReason() == null ? "Rejected by administrator" : request.rejectionReason().trim()
            );
        } else {
            hotel.setRejectionReason(null);
        }
        return HotelResponse.from(hotelRepository.save(hotel));
    }

    /**
     * Persists a discovered real hotel listing (e.g., from OpenStreetMap) into staypulse_hotel
     * so customers can view rooms and book completely inside StayPulse. Deduplicates by name + city.
     */
    @Transactional
    public HotelResponse onboardCatalogHotel(OnboardHotelRequest request) {
        String name = request.name().trim();
        String city = request.city().trim();

        return hotelRepository.findFirstByNameIgnoreCaseAndCityIgnoreCase(name, city)
                .map(HotelResponse::from)
                .orElseGet(() -> {
                    Hotel hotel = new Hotel();
                    hotel.setName(name);
                    hotel.setDescription(trimToNull(request.description()) != null
                            ? request.description().trim()
                            : "Book rooms directly on StayPulse at " + name + ", " + city + ".");
                    hotel.setCity(city);
                    hotel.setAddress(request.address().trim());
                    hotel.setState(trimToNull(request.state()));
                    hotel.setCountry(request.country() == null || request.country().isBlank()
                            ? "India"
                            : request.country().trim());
                    hotel.setAmenities(trimToNull(request.amenities()) != null
                            ? request.amenities().trim()
                            : "WiFi, AC, Parking, Room Service");
                    hotel.setRating(request.rating() != null ? request.rating() : BigDecimal.valueOf(4.2));
                    hotel.setStartingPrice(request.startingPrice() != null
                            ? request.startingPrice()
                            : BigDecimal.valueOf(3200));
                    hotel.setImageUrl(trimToNull(request.imageUrl()));
                    hotel.setManagerId(HotelCatalogSeeder.CATALOG_MANAGER_ID);
                    hotel.setManagerEmail(HotelCatalogSeeder.CATALOG_MANAGER_EMAIL);
                    hotel.setApprovalStatus(ApprovalStatus.APPROVED);
                    hotel.setRejectionReason(null);
                    return HotelResponse.from(hotelRepository.save(hotel));
                });
    }

    private Hotel findHotelOrThrow(Long id) {
        return hotelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel not found with id: " + id));
    }

    private void verifyOwnershipOrAdmin(Hotel hotel, JwtPrincipal principal) {
        if (!"ADMIN".equals(principal.role()) && !hotel.getManagerId().equals(principal.userId())) {
            throw new AccessDeniedException("You do not have permission to modify this hotel");
        }
    }

    private void applyRequest(Hotel hotel, HotelRequest request) {
        hotel.setName(request.name().trim());
        hotel.setDescription(trimToNull(request.description()));
        hotel.setCity(request.city().trim());
        hotel.setAddress(request.address().trim());
        hotel.setState(trimToNull(request.state()));
        hotel.setCountry(request.country() == null || request.country().isBlank()
                ? "India"
                : request.country().trim());
        hotel.setAmenities(trimToNull(request.amenities()));
        hotel.setRating(request.rating() == null ? BigDecimal.valueOf(4.0) : request.rating());
        hotel.setStartingPrice(request.startingPrice());
        hotel.setImageUrl(trimToNull(request.imageUrl()));
    }

    private String normalizeFilter(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private String trimToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
