package com.staypulse.authservice.dto;

import com.staypulse.authservice.entity.User;
import java.time.LocalDateTime;

public record UserProfileResponse(
    Long id,
    String name,
    String email,
    String phone,
    String role,
    LocalDateTime createdAt
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
            user.getId(),
            user.getName(),
            user.getEmail(),
            user.getPhone(),
            user.getRole(),
            user.getCreatedAt()
        );
    }
}
