package com.wipro.lab.student;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudentIntegrationControllerTest {

    @Test
    void publishesKafkaEventAndReturnsFallback() {
        List<String> sentTopics = new ArrayList<>();
        List<String> sentKeys = new ArrayList<>();
        List<String> sentValues = new ArrayList<>();

        KafkaTemplate<String, String> stubTemplate = new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(Map.of())) {
            @Override
            public CompletableFuture<SendResult<String, String>> send(String topic, String key, String data) {
                sentTopics.add(topic);
                sentKeys.add(key);
                sentValues.add(data);
                return CompletableFuture.completedFuture(null);
            }
        };

        CircuitBreakerRegistry registry = CircuitBreakerRegistry.ofDefaults();
        StudentIntegrationController controller = new StudentIntegrationController(stubTemplate, registry);

        Map<String, Object> published = controller.publishStudentEvent(Map.of(
                "studentID", 101,
                "studentName", "Aarav Sharma",
                "department", "CSE"
        ));
        assertEquals("EVENT_PUBLISHED", published.get("status"));
        assertEquals("student-events", published.get("topic"));
        assertEquals(List.of("student-events"), sentTopics);
        assertEquals(List.of("101"), sentKeys);
        assertTrue(sentValues.get(0).contains("Aarav Sharma"));

        Map<String, Object> fallback = controller.courseFallback(101L, true, new RuntimeException("down"));
        assertEquals("FALLBACK", fallback.get("source"));
        assertEquals("CLOSED", fallback.get("circuitBreakerState"));
    }
}
