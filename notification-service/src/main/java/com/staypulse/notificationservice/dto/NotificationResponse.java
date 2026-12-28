package com.staypulse.notificationservice.dto;

import com.staypulse.notificationservice.entity.Notification;
import java.time.LocalDateTime;

public record NotificationResponse(
    Long id,
    String eventId,
    String eventType,
    String title,
    String message,
    boolean read,
    LocalDateTime createdAt
) {
    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(
            n.getId(), n.getEventId(), n.getEventType(),
            n.getTitle(), n.getMessage(), n.isReadFlag(), n.getCreatedAt()
        );
    }
}
