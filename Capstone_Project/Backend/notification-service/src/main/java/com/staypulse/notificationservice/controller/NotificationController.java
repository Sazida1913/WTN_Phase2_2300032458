package com.staypulse.notificationservice.controller;

import com.staypulse.notificationservice.dto.NotificationResponse;
import com.staypulse.notificationservice.security.JwtPrincipal;
import com.staypulse.notificationservice.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/api/notifications/test")
    public Map<String, String> test() {
        return Map.of("service", "notification-service", "status", "UP");
    }

    @GetMapping("/api/notifications/my")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'MANAGER', 'ADMIN')")
    public ResponseEntity<List<NotificationResponse>> getMyNotifications(Authentication authentication) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(notificationService.getMyNotifications(principal));
    }

    @PatchMapping("/api/notifications/{id}/read")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'MANAGER', 'ADMIN')")
    public ResponseEntity<NotificationResponse> markAsRead(
            @PathVariable Long id, Authentication authentication) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(notificationService.markAsRead(id, principal));
    }

    @GetMapping("/api/admin/notifications")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<NotificationResponse>> listAll() {
        return ResponseEntity.ok(notificationService.listAllForAdmin());
    }
}
