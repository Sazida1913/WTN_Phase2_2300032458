package com.wipro.lab.marks;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@RestController
@RequestMapping("/api/marks/events")
@CrossOrigin(origins = "*")
public class MarksEventConsumer {

    private final List<String> receivedEvents = new CopyOnWriteArrayList<>();

    @KafkaListener(topics = "student-events", groupId = "marks-service-group")
    public void consumeStudentEvent(String message) {
        receivedEvents.add(message);
        System.out.println("[MARKS-SERVICE] Consumed student-events message: " + message);
    }

    @GetMapping
    public List<String> getReceivedEvents() {
        return receivedEvents;
    }
}
