package com.staypulse.authservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateUserRoleRequest(
    @NotBlank(message = "Role is required")
    @Pattern(
        regexp = "^(CUSTOMER|MANAGER|ADMIN)$",
        message = "Role must be CUSTOMER, MANAGER, or ADMIN"
    )
    String role
) {}
