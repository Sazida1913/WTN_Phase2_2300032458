package com.staypulse.notificationservice.kafka;

import com.staypulse.notificationservice.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class StayPulseEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(StayPulseEventConsumer.class);
    private final NotificationService notificationService;

    public StayPulseEventConsumer(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = "${app.kafka.topics.booking-events:staypulse.booking.events}")
    public void onBookingEvent(String payload) {
        log.debug("Consumed booking event payload");
        notificationService.processBookingEvent(payload);
    }

    @KafkaListener(topics = "${app.kafka.topics.payment-events:staypulse.payment.events}")
    public void onPaymentEvent(String payload) {
        log.debug("Consumed payment event payload");
        notificationService.processPaymentEvent(payload);
    }
}
