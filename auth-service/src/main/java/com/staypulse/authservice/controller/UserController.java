package com.staypulse.authservice.controller;

import com.staypulse.authservice.dto.UpdateProfileRequest;
import com.staypulse.authservice.dto.UpdateUserRoleRequest;
import com.staypulse.authservice.dto.UserProfileResponse;
import com.staypulse.authservice.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class UserController {

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/api/users/me")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'MANAGER', 'ADMIN')")
    public ResponseEntity<UserProfileResponse> getCurrentUser(Authentication authentication) {
        UserProfileResponse profile = authService.getCurrentUserProfile(authentication.getName());
        return ResponseEntity.ok(profile);
    }

    @PutMapping("/api/users/me")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'MANAGER', 'ADMIN')")
    public ResponseEntity<UserProfileResponse> updateCurrentUser(
            @Valid @RequestBody UpdateProfileRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(
                authService.updateCurrentUserProfile(authentication.getName(), request)
        );
    }

    @GetMapping("/api/customer/dashboard")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'MANAGER', 'ADMIN')")
    public ResponseEntity<Map<String, String>> customerDashboard(Authentication authentication) {
        return ResponseEntity.ok(Map.of(
                "area", "CUSTOMER",
                "user", authentication.getName(),
                "message", "Customer dashboard access granted"
        ));
    }

    @GetMapping("/api/manager/dashboard")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<Map<String, String>> managerDashboard(Authentication authentication) {
        return ResponseEntity.ok(Map.of(
                "area", "MANAGER",
                "user", authentication.getName(),
                "message", "Manager dashboard access granted"
        ));
    }

    @GetMapping("/api/admin/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> adminDashboard(Authentication authentication) {
        return ResponseEntity.ok(Map.of(
                "area", "ADMIN",
                "user", authentication.getName(),
                "message", "Admin dashboard access granted"
        ));
    }

    @GetMapping("/api/admin/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserProfileResponse>> listUsers() {
        return ResponseEntity.ok(authService.listAllUsers());
    }

    @PatchMapping("/api/admin/users/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserProfileResponse> updateUserRole(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRoleRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(
                authService.updateUserRole(id, request.role(), authentication.getName())
        );
    }
}
