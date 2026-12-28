package com.wipro.lab.resilience;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import java.util.*;

@SpringBootApplication
@RestController
@RequestMapping("/api/students")
public class ResilienceStudentApplication {

    private final CircuitBreakerRegistry registry;
    private final RestClient restClient = RestClient.create("http://localhost:8082");

    public ResilienceStudentApplication(CircuitBreakerRegistry registry) {
        this.registry = registry;
    }

    public static void main(String[] args) {
        SpringApplication.run(ResilienceStudentApplication.class, args);
    }

    @GetMapping("/{id}/courses")
    @CircuitBreaker(name = "courseService", fallbackMethod = "courseFallback")
    public Map<String, Object> getStudentCourses(@PathVariable Long id,
                                                 @RequestParam(defaultValue = "false") boolean simulateFailure) {
        if (simulateFailure) {
            throw new RuntimeException("Simulated Course Service failure");
        }
        Object courses = restClient.get().uri("/api/courses").retrieve().body(Object.class);
        return Map.of("studentID", id, "source", "course-service", "courses", courses);
    }

    public Map<String, Object> courseFallback(Long id, boolean simulateFailure, Throwable ex) {
        return Map.of(
                "studentID", id,
                "source", "FALLBACK",
                "message", "Course Service is temporarily unavailable. Please try again shortly.",
                "error", ex.getMessage(),
                "circuitBreakerState", registry.circuitBreaker("courseService").getState().name()
        );
    }

    @GetMapping("/circuit-state")
    public Map<String, Object> getCircuitState() {
        var cb = registry.circuitBreaker("courseService");
        return Map.of(
                "name", cb.getName(),
                "state", cb.getState().name(),
                "failureRate", cb.getMetrics().getFailureRate(),
                "numberOfFailedCalls", cb.getMetrics().getNumberOfFailedCalls(),
                "numberOfSuccessfulCalls", cb.getMetrics().getNumberOfSuccessfulCalls()
        );
    }
}
