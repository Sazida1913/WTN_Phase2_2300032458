package com.wipro.lab.student;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/students")
@CrossOrigin(origins = "*")
public class StudentIntegrationController {

    public static final String TOPIC = "student-events";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final CircuitBreakerRegistry circuitBreakerRegistry;
    private final RestClient courseClient;

    public StudentIntegrationController(KafkaTemplate<String, String> kafkaTemplate,
                                        CircuitBreakerRegistry circuitBreakerRegistry) {
        this.kafkaTemplate = kafkaTemplate;
        this.circuitBreakerRegistry = circuitBreakerRegistry;
        this.courseClient = RestClient.create("http://localhost:8082");
    }

    @PostMapping("/register-event")
    public Map<String, Object> publishStudentEvent(@RequestBody Map<String, Object> student) {
        String id = String.valueOf(student.getOrDefault("studentID", System.currentTimeMillis()));
        String payload = String.format(
                "{\"event\":\"STUDENT_REGISTERED\",\"studentID\":\"%s\",\"studentName\":\"%s\",\"department\":\"%s\",\"timestamp\":\"%s\"}",
                id,
                student.getOrDefault("studentName", "Unknown"),
                student.getOrDefault("department", "CSE"),
                Instant.now()
        );
        kafkaTemplate.send(TOPIC, id, payload);
        return Map.of("status", "EVENT_PUBLISHED", "topic", TOPIC, "payload", payload);
    }

    @GetMapping("/{id}/courses")
    @CircuitBreaker(name = "courseService", fallbackMethod = "courseFallback")
    public Map<String, Object> getStudentCourses(@PathVariable Long id,
                                                 @RequestParam(defaultValue = "false") boolean simulateFailure) {
        if (simulateFailure) {
            throw new RuntimeException("Simulated Course Service failure");
        }
        Object courses = courseClient.get().uri("/api/courses").retrieve().body(Object.class);
        return Map.of("studentID", id, "source", "course-service", "courses", courses);
    }

    public Map<String, Object> courseFallback(Long id, boolean simulateFailure, Throwable ex) {
        return Map.of(
                "studentID", id,
                "source", "FALLBACK",
                "message", "Course Service is temporarily unavailable.",
                "error", ex.getMessage() == null ? "Unavailable" : ex.getMessage(),
                "circuitBreakerState", circuitBreakerRegistry.circuitBreaker("courseService").getState().name()
        );
    }

    @GetMapping("/circuit-state")
    public Map<String, Object> getCircuitState() {
        var cb = circuitBreakerRegistry.circuitBreaker("courseService");
        return Map.of(
                "name", cb.getName(),
                "state", cb.getState().name(),
                "failureRate", cb.getMetrics().getFailureRate(),
                "failedCalls", cb.getMetrics().getNumberOfFailedCalls(),
                "successfulCalls", cb.getMetrics().getNumberOfSuccessfulCalls()
        );
    }
}
