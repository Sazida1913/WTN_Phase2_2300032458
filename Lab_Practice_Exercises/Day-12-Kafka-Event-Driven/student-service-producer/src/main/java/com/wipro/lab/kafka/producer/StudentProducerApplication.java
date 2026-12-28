package com.wipro.lab.kafka.producer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.Map;

@SpringBootApplication
@RestController
@RequestMapping("/api/students")
public class StudentProducerApplication {

    public static final String TOPIC = "student-events";
    private final KafkaTemplate<String, String> kafkaTemplate;

    public StudentProducerApplication(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public static void main(String[] args) {
        SpringApplication.run(StudentProducerApplication.class, args);
    }

    @PostMapping("/register")
    public Map<String, Object> registerStudent(@RequestBody Map<String, Object> student) {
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
}
