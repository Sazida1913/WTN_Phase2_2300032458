package com.staypulse.authservice.dto;

public record AuthResponse(
    String token,
    String tokenType,
    long expiresIn,
    UserProfileResponse user
) {}
