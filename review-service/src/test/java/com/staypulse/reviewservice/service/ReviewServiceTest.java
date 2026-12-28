package com.staypulse.reviewservice.service;

import com.staypulse.reviewservice.client.BookingEligibilitySummary;
import com.staypulse.reviewservice.client.BookingServiceClient;
import com.staypulse.reviewservice.dto.ReviewRequest;
import com.staypulse.reviewservice.dto.ReviewResponse;
import com.staypulse.reviewservice.entity.Review;
import com.staypulse.reviewservice.repository.ReviewRepository;
import com.staypulse.reviewservice.security.JwtPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock private ReviewRepository reviewRepository;
    @Mock private BookingServiceClient bookingServiceClient;

    private ReviewService reviewService;
    private JwtPrincipal customer;

    @BeforeEach
    void setUp() {
        reviewService = new ReviewService(reviewRepository, bookingServiceClient);
        customer = new JwtPrincipal(5L, "cust@staypulse.com", "CUSTOMER");
    }

    @Test
    void allowsReviewOnlyForCompletedStayOwnedByCustomer() {
        when(bookingServiceClient.getBooking(10L, "Bearer t"))
                .thenReturn(new BookingEligibilitySummary(10L, 1L, 5L, "cust@staypulse.com", "CHECKED_OUT"));
        when(reviewRepository.existsByBookingId(10L)).thenReturn(false);
        when(reviewRepository.save(any(Review.class))).thenAnswer(inv -> {
            Review r = inv.getArgument(0);
            r.setId(9L);
            return r;
        });

        ReviewResponse res = reviewService.submitReview(
                new ReviewRequest(10L, 5, "Wonderful stay", "Clean rooms and friendly staff."),
                customer, "Bearer t"
        );
        assertEquals(9L, res.id());
        assertEquals(5, res.rating());
    }

    @Test
    void rejectsReviewForUncompletedOrForeignOrDuplicateBooking() {
        when(bookingServiceClient.getBooking(11L, "Bearer t"))
                .thenReturn(new BookingEligibilitySummary(11L, 1L, 5L, "cust@staypulse.com", "CONFIRMED"));
        assertThrows(IllegalArgumentException.class, () -> reviewService.submitReview(
                new ReviewRequest(11L, 4, "Too early", "Not checked out yet"), customer, "Bearer t"
        ));

        when(bookingServiceClient.getBooking(12L, "Bearer t"))
                .thenReturn(new BookingEligibilitySummary(12L, 1L, 99L, "other@staypulse.com", "CHECKED_OUT"));
        assertThrows(AccessDeniedException.class, () -> reviewService.submitReview(
                new ReviewRequest(12L, 4, "Not mine", "Someone else's stay"), customer, "Bearer t"
        ));

        when(bookingServiceClient.getBooking(13L, "Bearer t"))
                .thenReturn(new BookingEligibilitySummary(13L, 1L, 5L, "cust@staypulse.com", "CHECKED_OUT"));
        when(reviewRepository.existsByBookingId(13L)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> reviewService.submitReview(
                new ReviewRequest(13L, 4, "Duplicate", "Already reviewed"), customer, "Bearer t"
        ));
    }

    @Test
    void preventsDeletingAnotherUsersReviewUnlessAdmin() {
        Review r = new Review();
        r.setId(1L);
        r.setCustomerId(99L);
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(r));

        assertThrows(AccessDeniedException.class, () -> reviewService.deleteReview(1L, customer));
        reviewService.deleteReview(1L, new JwtPrincipal(1L, "admin@staypulse.com", "ADMIN"));
        verify(reviewRepository).delete(r);
    }
}
