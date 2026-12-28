package com.staypulse.paymentservice.security;
public record JwtPrincipal(Long userId, String email, String role) {}
