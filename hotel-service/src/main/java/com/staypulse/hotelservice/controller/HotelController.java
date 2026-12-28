package com.staypulse.hotelservice.controller;

import com.staypulse.hotelservice.dto.HotelApprovalRequest;
import com.staypulse.hotelservice.dto.HotelListingResponse;
import com.staypulse.hotelservice.dto.HotelRequest;
import com.staypulse.hotelservice.dto.HotelResponse;
import com.staypulse.hotelservice.dto.HotelSearchResponse;
import com.staypulse.hotelservice.dto.OnboardHotelRequest;
import com.staypulse.hotelservice.entity.ApprovalStatus;
import com.staypulse.hotelservice.security.JwtPrincipal;
import com.staypulse.hotelservice.service.ExternalHotelSearchService;
import com.staypulse.hotelservice.service.HotelService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
public class HotelController {

    private final HotelService hotelService;
    private final ExternalHotelSearchService externalHotelSearchService;

    public HotelController(
            HotelService hotelService,
            ExternalHotelSearchService externalHotelSearchService) {
        this.hotelService = hotelService;
        this.externalHotelSearchService = externalHotelSearchService;
    }

    @GetMapping("/api/hotels/test")
    public Map<String, String> test() {
        return Map.of("service", "hotel-service", "status", "UP");
    }

    @GetMapping("/api/hotels/search")
    public ResponseEntity<HotelSearchResponse> searchCombinedHotels(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) BigDecimal minRating,
            @RequestParam(defaultValue = "true") boolean includeExternal,
            @RequestParam(defaultValue = "false") boolean includeUnrated) {

        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new IllegalArgumentException("Minimum price cannot exceed maximum price");
        }

        List<HotelListingResponse> combined = new ArrayList<>();
        List<String> providers = new ArrayList<>();
        int stayPulseCount = 0;
        int externalCount = 0;
        int hiddenByPrice = 0;
        int hiddenByRating = 0;
        boolean livePricing = false;

        // 1) StayPulse MySQL approved hotels (support fuzzy typo matching on name)
        List<HotelResponse> dbHotels = hotelService.searchApprovedHotels(city, null, minPrice, maxPrice, minRating);
        for (HotelResponse h : dbHotels) {
            if (name != null && !name.isBlank() && !externalHotelSearchService.matchesFuzzyName(h.name(), name)) {
                continue;
            }
            String q = URLEncoder.encode((h.name() + " " + h.city()).trim(), StandardCharsets.UTF_8);
            combined.add(new HotelListingResponse(
                    h.id(), null, "STAYPULSE", h.name(), h.description(),
                    h.city(), h.state(), h.country(), h.address(), h.amenities(),
                    h.rating(), null, null, h.startingPrice(), "INR", true,
                    h.imageUrl(), null, null,
                    "https://www.booking.com/searchresults.html?ss=" + q,
                    "https://www.google.com/travel/hotels?q=" + q,
                    null, null, true
            ));
            stayPulseCount++;
        }
        if (stayPulseCount > 0) {
            providers.add("STAYPULSE");
            livePricing = true;
        }

        // Deduplicate external results that already exist in StayPulse MySQL so users always book directly!
        java.util.Set<String> existingKeys = new java.util.HashSet<>();
        for (HotelListingResponse h : combined) {
            existingKeys.add(dedupeKey(h.name(), h.city()));
        }

        // 2) Real external hotel directory (Google Hotels via SerpApi if configured, else OpenStreetMap)
        if (includeExternal) {
            ExternalHotelSearchService.ExternalSearchResult ext =
                    externalHotelSearchService.searchHotels(city, name);

            if (!ext.hotels().isEmpty() && !providers.contains(ext.provider())) {
                providers.add(ext.provider());
            }
            if (ext.livePricingAvailable()) {
                livePricing = true;
            }

            for (HotelListingResponse h : ext.hotels()) {
                if (existingKeys.contains(dedupeKey(h.name(), h.city()))) {
                    continue;
                }
                if (name != null && !name.isBlank()
                        && !externalHotelSearchService.matchesFuzzyName(h.name(), name)) {
                    continue;
                }

                boolean priceFilterActive = (minPrice != null || maxPrice != null);
                if (priceFilterActive) {
                    if (h.startingPrice() == null) {
                        if (!includeUnrated) {
                            hiddenByPrice++;
                            continue;
                        }
                    } else {
                        if (minPrice != null && h.startingPrice().compareTo(minPrice) < 0) continue;
                        if (maxPrice != null && h.startingPrice().compareTo(maxPrice) > 0) continue;
                    }
                }

                if (minRating != null) {
                    if (h.rating() == null) {
                        if (!includeUnrated) {
                            hiddenByRating++;
                            continue;
                        }
                    } else if (h.rating().compareTo(minRating) < 0) {
                        continue;
                    }
                }

                combined.add(h);
                existingKeys.add(dedupeKey(h.name(), h.city()));
                externalCount++;
            }
        }

        String notice = null;
        if (externalCount > 0 && providers.contains("OPENSTREETMAP")) {
            notice = "Showing StayPulse hotels and real directory listings. Click 'View Rooms & Book' on any hotel to check rooms and book directly inside StayPulse.";
        }

        return ResponseEntity.ok(new HotelSearchResponse(
                combined,
                combined.size(),
                stayPulseCount,
                externalCount,
                hiddenByPrice,
                hiddenByRating,
                providers,
                livePricing,
                notice
        ));
    }

    @PostMapping("/api/hotels/onboard")
    public ResponseEntity<HotelResponse> onboardHotel(@Valid @RequestBody OnboardHotelRequest request) {
        return ResponseEntity.ok(hotelService.onboardCatalogHotel(request));
    }

    private String dedupeKey(String name, String city) {
        String n = name == null ? "" : name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]", "");
        String c = city == null ? "" : city.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return n + "|" + c;
    }

    @GetMapping("/api/hotels")
    public ResponseEntity<List<HotelResponse>> searchHotels(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) BigDecimal minRating) {
        return ResponseEntity.ok(
                hotelService.searchApprovedHotels(city, name, minPrice, maxPrice, minRating)
        );
    }

    @GetMapping("/api/hotels/my")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<List<HotelResponse>> getMyHotels(Authentication authentication) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(hotelService.getManagerHotels(principal));
    }

    @GetMapping("/api/hotels/{id}")
    public ResponseEntity<HotelResponse> getHotelById(
            @PathVariable Long id, Authentication authentication) {
        JwtPrincipal principal = (authentication != null && authentication.getPrincipal() instanceof JwtPrincipal p)
                ? p
                : null;
        return ResponseEntity.ok(hotelService.getHotelById(id, principal));
    }

    @PostMapping("/api/hotels")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<HotelResponse> registerHotel(
            @Valid @RequestBody HotelRequest request, Authentication authentication) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(hotelService.registerHotel(request, principal));
    }

    @PutMapping("/api/hotels/{id}")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<HotelResponse> updateHotel(
            @PathVariable Long id,
            @Valid @RequestBody HotelRequest request,
            Authentication authentication) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(hotelService.updateHotel(id, request, principal));
    }

    @DeleteMapping("/api/hotels/{id}")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<Void> deleteHotel(
            @PathVariable Long id, Authentication authentication) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        hotelService.deleteHotel(id, principal);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/admin/hotels")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<HotelResponse>> listHotelsForAdmin(
            @RequestParam(required = false) ApprovalStatus status) {
        return ResponseEntity.ok(hotelService.listHotelsForAdmin(status));
    }

    @PatchMapping("/api/admin/hotels/{id}/approval")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<HotelResponse> approveHotel(
            @PathVariable Long id,
            @Valid @RequestBody HotelApprovalRequest request) {
        return ResponseEntity.ok(hotelService.updateApproval(id, request));
    }
}
