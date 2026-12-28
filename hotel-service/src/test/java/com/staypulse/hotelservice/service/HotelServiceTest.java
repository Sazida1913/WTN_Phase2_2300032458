package com.staypulse.hotelservice.service;

import com.staypulse.hotelservice.dto.HotelApprovalRequest;
import com.staypulse.hotelservice.dto.HotelRequest;
import com.staypulse.hotelservice.dto.HotelResponse;
import com.staypulse.hotelservice.entity.ApprovalStatus;
import com.staypulse.hotelservice.entity.Hotel;
import com.staypulse.hotelservice.exception.ResourceNotFoundException;
import com.staypulse.hotelservice.repository.HotelRepository;
import com.staypulse.hotelservice.security.JwtPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HotelServiceTest {

    @Mock
    private HotelRepository hotelRepository;

    private HotelService hotelService;
    private JwtPrincipal managerPrincipal;
    private JwtPrincipal otherManagerPrincipal;
    private JwtPrincipal adminPrincipal;

    @BeforeEach
    void setUp() {
        hotelService = new HotelService(hotelRepository);
        managerPrincipal = new JwtPrincipal(10L, "manager@staypulse.com", "MANAGER");
        otherManagerPrincipal = new JwtPrincipal(20L, "other@staypulse.com", "MANAGER");
        adminPrincipal = new JwtPrincipal(1L, "admin@staypulse.com", "ADMIN");
    }

    private HotelRequest sampleRequest() {
        return new HotelRequest(
                "Grand Pulse",
                "Luxury city hotel",
                "Hyderabad",
                "123 Jubilee Hills",
                "Telangana",
                "India",
                "WiFi, Pool, Breakfast",
                BigDecimal.valueOf(4.5),
                BigDecimal.valueOf(4500),
                null
        );
    }

    private Hotel savedHotel(Long id, Long managerId, ApprovalStatus status) {
        Hotel h = new Hotel();
        h.setId(id);
        h.setName("Grand Pulse");
        h.setCity("Hyderabad");
        h.setAddress("123 Jubilee Hills");
        h.setStartingPrice(BigDecimal.valueOf(4500));
        h.setRating(BigDecimal.valueOf(4.5));
        h.setManagerId(managerId);
        h.setManagerEmail("manager@staypulse.com");
        h.setApprovalStatus(status);
        return h;
    }

    @Test
    void managerRegistrationStartsAsPendingAndUsesJwtOwnership() {
        when(hotelRepository.save(any(Hotel.class))).thenAnswer(inv -> inv.getArgument(0));

        HotelResponse response = hotelService.registerHotel(sampleRequest(), managerPrincipal);

        ArgumentCaptor<Hotel> captor = ArgumentCaptor.forClass(Hotel.class);
        verify(hotelRepository).save(captor.capture());
        assertEquals(10L, captor.getValue().getManagerId());
        assertEquals("manager@staypulse.com", captor.getValue().getManagerEmail());
        assertEquals(ApprovalStatus.PENDING, response.approvalStatus());
    }

    @Test
    void adminRegistrationStartsAsApproved() {
        when(hotelRepository.save(any(Hotel.class))).thenAnswer(inv -> inv.getArgument(0));
        HotelResponse response = hotelService.registerHotel(sampleRequest(), adminPrincipal);
        assertEquals(ApprovalStatus.APPROVED, response.approvalStatus());
    }

    @Test
    void nonOwnerManagerCannotUpdateHotel() {
        when(hotelRepository.findById(5L)).thenReturn(Optional.of(savedHotel(5L, 10L, ApprovalStatus.APPROVED)));
        assertThrows(
                AccessDeniedException.class,
                () -> hotelService.updateHotel(5L, sampleRequest(), otherManagerPrincipal)
        );
    }

    @Test
    void ownerUpdatingRejectedHotelResetsStatusToPending() {
        Hotel rejected = savedHotel(5L, 10L, ApprovalStatus.REJECTED);
        rejected.setRejectionReason("Incomplete address");
        when(hotelRepository.findById(5L)).thenReturn(Optional.of(rejected));
        when(hotelRepository.save(any(Hotel.class))).thenAnswer(inv -> inv.getArgument(0));

        HotelResponse updated = hotelService.updateHotel(5L, sampleRequest(), managerPrincipal);
        assertEquals(ApprovalStatus.PENDING, updated.approvalStatus());
        assertNull(updated.rejectionReason());
    }

    @Test
    void pendingHotelHiddenFromPublicAndVisibleToOwnerAndAdmin() {
        Hotel pending = savedHotel(5L, 10L, ApprovalStatus.PENDING);
        when(hotelRepository.findById(5L)).thenReturn(Optional.of(pending));

        assertThrows(ResourceNotFoundException.class, () -> hotelService.getHotelById(5L, null));
        assertThrows(
                ResourceNotFoundException.class,
                () -> hotelService.getHotelById(5L, new JwtPrincipal(99L, "cust@staypulse.com", "CUSTOMER"))
        );
        assertEquals(5L, hotelService.getHotelById(5L, managerPrincipal).id());
        assertEquals(5L, hotelService.getHotelById(5L, adminPrincipal).id());
    }

    @Test
    void searchRejectsMinPriceGreaterThanMaxPrice() {
        assertThrows(
                IllegalArgumentException.class,
                () -> hotelService.searchApprovedHotels("Hyderabad", null, BigDecimal.valueOf(5000), BigDecimal.valueOf(2000), null)
        );
    }

    @Test
    void adminApprovalAndRejectionWorkProperly() {
        Hotel pending = savedHotel(5L, 10L, ApprovalStatus.PENDING);
        when(hotelRepository.findById(5L)).thenReturn(Optional.of(pending));
        when(hotelRepository.save(any(Hotel.class))).thenAnswer(inv -> inv.getArgument(0));

        HotelResponse rejected = hotelService.updateApproval(
                5L, new HotelApprovalRequest(ApprovalStatus.REJECTED, "Needs verification")
        );
        assertEquals(ApprovalStatus.REJECTED, rejected.approvalStatus());
        assertEquals("Needs verification", rejected.rejectionReason());

        HotelResponse approved = hotelService.updateApproval(
                5L, new HotelApprovalRequest(ApprovalStatus.APPROVED, null)
        );
        assertEquals(ApprovalStatus.APPROVED, approved.approvalStatus());
        assertNull(approved.rejectionReason());
    }

    @Test
    void searchDelegatesWithApprovedStatusOnly() {
        when(hotelRepository.searchHotels(
                eq(ApprovalStatus.APPROVED), eq("Hyderabad"), isNull(), isNull(), eq(BigDecimal.valueOf(5000)), eq(BigDecimal.valueOf(4.0))
        )).thenReturn(List.of(savedHotel(1L, 10L, ApprovalStatus.APPROVED)));

        List<HotelResponse> results = hotelService.searchApprovedHotels(
                " Hyderabad ", "  ", null, BigDecimal.valueOf(5000), BigDecimal.valueOf(4.0)
        );
        assertEquals(1, results.size());
    }
}
