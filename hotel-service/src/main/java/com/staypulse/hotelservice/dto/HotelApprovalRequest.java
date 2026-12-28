package com.staypulse.hotelservice.dto;

import com.staypulse.hotelservice.entity.ApprovalStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record HotelApprovalRequest(
    @NotNull(message = "Approval status is required")
    ApprovalStatus status,

    @Size(max = 500, message = "Rejection reason must not exceed 500 characters")
    String rejectionReason
) {}
