package com.staypulse.hotelservice.service;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;

class ExternalHotelSearchServiceTest {

    private final ExternalHotelSearchService service =
            new ExternalHotelSearchService(new ObjectMapper(), "", true);

    @Test
    void matchesExactAndOneLetterTypoHotelNames() {
        assertTrue(service.matchesFuzzyName("Novotel Vijayawada Varun", "novotel"));
        assertTrue(service.matchesFuzzyName("Novotel Vijayawada Varun", "novetel"));
        assertTrue(service.matchesFuzzyName("Hotel DV Manor", "dv manor"));
        assertFalse(service.matchesFuzzyName("Minerva Grand", "novotel"));
    }

    @Test
    void blankNameQueryMatchesEverything() {
        assertTrue(service.matchesFuzzyName("Taj Krishna", ""));
        assertTrue(service.matchesFuzzyName("Taj Krishna", null));
    }

    @Test
    void reportsSerpApiUnconfiguredWhenKeyBlank() {
        assertFalse(service.isSerpApiConfigured());
    }
}
