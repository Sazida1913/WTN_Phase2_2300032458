package com.staypulse.hotelservice.security;

public record JwtPrincipal(Long userId, String email, String role) {}
