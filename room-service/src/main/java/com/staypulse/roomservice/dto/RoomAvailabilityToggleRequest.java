package com.staypulse.roomservice.dto;

import jakarta.validation.constraints.NotNull;

public record RoomAvailabilityToggleRequest(
    @NotNull(message = "Active status is required")
    Boolean active
) {}
