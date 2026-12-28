package com.staypulse.reviewservice.service;

import com.staypulse.reviewservice.client.BookingEligibilitySummary;
import com.staypulse.reviewservice.client.BookingServiceClient;
import com.staypulse.reviewservice.dto.HotelRatingSummaryResponse;
import com.staypulse.reviewservice.dto.ReviewRequest;
import com.staypulse.reviewservice.dto.ReviewResponse;
import com.staypulse.reviewservice.entity.Review;
import com.staypulse.reviewservice.exception.ResourceNotFoundException;
import com.staypulse.reviewservice.repository.ReviewRepository;
import com.staypulse.reviewservice.security.JwtPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingServiceClient bookingServiceClient;

    public ReviewService(ReviewRepository reviewRepository, BookingServiceClient bookingServiceClient) {
        this.reviewRepository = reviewRepository;
        this.bookingServiceClient = bookingServiceClient;
    }

    @Transactional
    public ReviewResponse submitReview(ReviewRequest request, JwtPrincipal principal, String authHeader) {
        BookingEligibilitySummary booking = bookingServiceClient.getBooking(request.bookingId(), authHeader);

        if (!booking.customerId().equals(principal.userId())) {
            throw new AccessDeniedException("You can only review your own completed stays");
        }
        if (!"CHECKED_OUT".equalsIgnoreCase(booking.status())) {
            throw new IllegalArgumentException(
                    "Only completed stays (CHECKED_OUT) are eligible for a review. Current status: " + booking.status()
            );
        }
        if (reviewRepository.existsByBookingId(request.bookingId())) {
            throw new IllegalStateException("You have already submitted a review for this booking");
        }

        Review review = new Review();
        review.setHotelId(booking.hotelId());
        review.setBookingId(booking.id());
        review.setCustomerId(principal.userId());
        review.setCustomerEmail(principal.email());
        review.setRating(request.rating());
        review.setTitle(request.title().trim());
        review.setComment(request.comment().trim());
        return ReviewResponse.from(reviewRepository.save(review));
    }

    @Transactional(readOnly = true)
    public HotelRatingSummaryResponse getHotelReviews(Long hotelId) {
        List<ReviewResponse> reviews = reviewRepository.findByHotelIdOrderByCreatedAtDesc(hotelId)
                .stream().map(ReviewResponse::from).toList();
        Double avg = reviewRepository.averageRatingForHotel(hotelId);
        double roundedAvg = avg == null ? 0.0 : BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP).doubleValue();
        return new HotelRatingSummaryResponse(hotelId, roundedAvg, reviews.size(), reviews);
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> getMyReviews(JwtPrincipal principal) {
        return reviewRepository.findByCustomerIdOrderByCreatedAtDesc(principal.userId())
                .stream().map(ReviewResponse::from).toList();
    }

    @Transactional
    public void deleteReview(Long reviewId, JwtPrincipal principal) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));
        if (!"ADMIN".equals(principal.role()) && !review.getCustomerId().equals(principal.userId())) {
            throw new AccessDeniedException("You do not have permission to delete this review");
        }
        reviewRepository.delete(review);
    }
}
