package com.wipro.lab.marks;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MarksEventConsumerTest {

    @Test
    void storesConsumedStudentRegistrationEvent() {
        MarksEventConsumer consumer = new MarksEventConsumer();
        String event = "{\"event\":\"STUDENT_REGISTERED\",\"studentID\":\"101\"}";
        consumer.consumeStudentEvent(event);
        assertEquals(1, consumer.getReceivedEvents().size());
        assertEquals(event, consumer.getReceivedEvents().get(0));
    }
}
