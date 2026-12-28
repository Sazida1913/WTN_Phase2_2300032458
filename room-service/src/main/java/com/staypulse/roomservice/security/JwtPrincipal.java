package com.staypulse.roomservice.security;

public record JwtPrincipal(Long userId, String email, String role) {}
