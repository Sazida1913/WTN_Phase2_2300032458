package com.staypulse.notificationservice.service;

import com.staypulse.notificationservice.dto.NotificationResponse;
import com.staypulse.notificationservice.entity.Notification;
import com.staypulse.notificationservice.entity.ProcessedEvent;
import com.staypulse.notificationservice.repository.NotificationRepository;
import com.staypulse.notificationservice.repository.ProcessedEventRepository;
import com.staypulse.notificationservice.security.JwtPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final ObjectMapper objectMapper;

    public NotificationService(
            NotificationRepository notificationRepository,
            ProcessedEventRepository processedEventRepository,
            ObjectMapper objectMapper) {
        this.notificationRepository = notificationRepository;
        this.processedEventRepository = processedEventRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public boolean processBookingEvent(String payload) {
        JsonNode node = objectMapper.readTree(payload);
        String eventId = requiredText(node, "eventId");
        String eventType = requiredText(node, "eventType");

        if (processedEventRepository.existsById(eventId)) {
            log.info("Ignoring duplicate booking event {}", eventId);
            return false;
        }

        Long customerId = node.get("customerId").asLong();
        String customerEmail = requiredText(node, "customerEmail");
        String ref = requiredText(node, "bookingReference");
        String hotelName = node.path("hotelName").asText("your hotel");

        String title;
        String message;
        switch (eventType) {
            case "BookingCreated", "BookingConfirmed" -> {
                title = "Booking Confirmed — " + ref;
                message = "Your stay at " + hotelName + " (Ref: " + ref + ") is confirmed.";
            }
            case "BookingCancelled" -> {
                title = "Booking Cancelled — " + ref;
                message = "Your booking at " + hotelName + " (Ref: " + ref + ") has been cancelled.";
            }
            default -> {
                title = "Booking Update — " + ref;
                message = "Booking " + ref + " status updated (" + eventType + ").";
            }
        }

        persistNotification(eventId, eventType, customerId, customerEmail, title, message);
        return true;
    }

    @Transactional
    public boolean processPaymentEvent(String payload) {
        JsonNode node = objectMapper.readTree(payload);
        String eventId = requiredText(node, "eventId");
        String eventType = requiredText(node, "eventType");

        if (processedEventRepository.existsById(eventId)) {
            log.info("Ignoring duplicate payment event {}", eventId);
            return false;
        }

        Long customerId = node.get("customerId").asLong();
        String customerEmail = requiredText(node, "customerEmail");
        String bookingRef = requiredText(node, "bookingReference");
        String invoice = node.path("invoiceNumber").asText("");
        String amount = node.path("amount").asText("");
        String currency = node.path("currency").asText("INR");

        String title = "PaymentRefunded".equals(eventType)
                ? "Refund Processed — " + bookingRef
                : "Payment Confirmed — " + bookingRef;
        String message = "PaymentRefunded".equals(eventType)
                ? "Refund of " + currency + " " + amount + " for booking " + bookingRef + " has been processed."
                : "Payment of " + currency + " " + amount + " received for booking " + bookingRef
                        + (invoice.isBlank() ? "." : " (Invoice: " + invoice + ").");

        persistNotification(eventId, eventType, customerId, customerEmail, title, message);
        return true;
    }

    private void persistNotification(
            String eventId, String eventType, Long userId, String email, String title, String message) {
        processedEventRepository.save(new ProcessedEvent(eventId, eventType));

        Notification n = new Notification();
        n.setEventId(eventId);
        n.setEventType(eventType);
        n.setRecipientUserId(userId);
        n.setRecipientEmail(email);
        n.setTitle(title);
        n.setMessage(message);
        n.setReadFlag(false);
        notificationRepository.save(n);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(JwtPrincipal principal) {
        return notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(principal.userId())
                .stream().map(NotificationResponse::from).toList();
    }

    @Transactional
    public NotificationResponse markAsRead(Long id, JwtPrincipal principal) {
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Notification not found"));
        if (!"ADMIN".equals(principal.role()) && !n.getRecipientUserId().equals(principal.userId())) {
            throw new AccessDeniedException("You do not have permission to modify this notification");
        }
        n.setReadFlag(true);
        return NotificationResponse.from(notificationRepository.save(n));
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listAllForAdmin() {
        return notificationRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(NotificationResponse::from).toList();
    }

    private String requiredText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.asText().isBlank()) {
            throw new IllegalArgumentException("Missing required event field: " + field);
        }
        return value.asText();
    }
}
