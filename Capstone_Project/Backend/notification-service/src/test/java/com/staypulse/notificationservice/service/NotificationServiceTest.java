package com.staypulse.notificationservice.service;

import com.staypulse.notificationservice.entity.Notification;
import com.staypulse.notificationservice.entity.ProcessedEvent;
import com.staypulse.notificationservice.repository.NotificationRepository;
import com.staypulse.notificationservice.repository.ProcessedEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private ProcessedEventRepository processedEventRepository;

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService(
                notificationRepository, processedEventRepository, new ObjectMapper()
        );
    }

    @Test
    void processesBookingConfirmedEventAndDeduplicatesReplays() {
        String eventJson = """
                {
                  "eventId": "evt-101",
                  "eventType": "BookingConfirmed",
                  "customerId": 5,
                  "customerEmail": "cust@staypulse.com",
                  "bookingReference": "SP-AAAA1111",
                  "hotelName": "Grand Pulse"
                }
                """;

        when(processedEventRepository.existsById("evt-101")).thenReturn(false).thenReturn(true);

        assertTrue(notificationService.processBookingEvent(eventJson));
        assertFalse(notificationService.processBookingEvent(eventJson));

        verify(processedEventRepository, times(1)).save(any(ProcessedEvent.class));
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository, times(1)).save(captor.capture());
        assertEquals("BookingConfirmed", captor.getValue().getEventType());
        assertTrue(captor.getValue().getMessage().contains("SP-AAAA1111"));
    }

    @Test
    void processesPaymentCompletedEventWithInvoice() {
        String eventJson = """
                {
                  "eventId": "evt-pay-1",
                  "eventType": "PaymentCompleted",
                  "customerId": 5,
                  "customerEmail": "cust@staypulse.com",
                  "bookingReference": "SP-AAAA1111",
                  "invoiceNumber": "INV-998877",
                  "amount": 9000,
                  "currency": "INR"
                }
                """;

        when(processedEventRepository.existsById("evt-pay-1")).thenReturn(false);

        assertTrue(notificationService.processPaymentEvent(eventJson));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertTrue(captor.getValue().getMessage().contains("INV-998877"));
        assertTrue(captor.getValue().getTitle().contains("Payment Confirmed"));
    }

    @Test
    void rejectsMalformedEventMissingEventId() {
        String badJson = """
                { "eventType": "BookingConfirmed" }
                """;
        assertThrows(IllegalArgumentException.class, () -> notificationService.processBookingEvent(badJson));
        verify(notificationRepository, never()).save(any());
    }
}
