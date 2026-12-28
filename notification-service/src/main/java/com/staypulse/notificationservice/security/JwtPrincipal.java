package com.staypulse.notificationservice.security;
public record JwtPrincipal(Long userId, String email, String role) {}
