package com.wipro.lab.kafka.consumer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

@SpringBootApplication
@RestController
@RequestMapping("/api/marks/events")
public class MarksConsumerApplication {

    private final List<String> receivedEvents = new CopyOnWriteArrayList<>();

    public static void main(String[] args) {
        SpringApplication.run(MarksConsumerApplication.class, args);
    }

    @KafkaListener(topics = "student-events", groupId = "marks-service-group")
    public void consumeStudentRegistrationEvent(String message) {
        receivedEvents.add(message);
        System.out.println("[MARKS-SERVICE] Received student-events message: " + message);
    }

    @GetMapping
    public List<String> getReceivedEvents() {
        return receivedEvents;
    }
}
