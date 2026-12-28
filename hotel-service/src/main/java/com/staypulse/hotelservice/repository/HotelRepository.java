package com.staypulse.hotelservice.repository;

import com.staypulse.hotelservice.entity.ApprovalStatus;
import com.staypulse.hotelservice.entity.Hotel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface HotelRepository extends JpaRepository<Hotel, Long> {

    @Query("""
        SELECT h FROM Hotel h
        WHERE h.approvalStatus = :status
          AND (:city IS NULL OR LOWER(h.city) LIKE LOWER(CONCAT('%', :city, '%')))
          AND (:name IS NULL OR LOWER(h.name) LIKE LOWER(CONCAT('%', :name, '%')))
          AND (:minPrice IS NULL OR h.startingPrice >= :minPrice)
          AND (:maxPrice IS NULL OR h.startingPrice <= :maxPrice)
          AND (:minRating IS NULL OR h.rating >= :minRating)
        ORDER BY h.rating DESC, h.startingPrice ASC
    """)
    List<Hotel> searchHotels(
            @Param("status") ApprovalStatus status,
            @Param("city") String city,
            @Param("name") String name,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("minRating") BigDecimal minRating
    );

    List<Hotel> findByManagerIdOrderByCreatedAtDesc(Long managerId);

    List<Hotel> findByApprovalStatusOrderByCreatedAtDesc(ApprovalStatus status);

    List<Hotel> findAllByOrderByCreatedAtDesc();

    java.util.Optional<Hotel> findFirstByNameIgnoreCaseAndCityIgnoreCase(String name, String city);
}
