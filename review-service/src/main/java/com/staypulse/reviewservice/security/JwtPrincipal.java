package com.staypulse.reviewservice.security;
public record JwtPrincipal(Long userId, String email, String role) {}
