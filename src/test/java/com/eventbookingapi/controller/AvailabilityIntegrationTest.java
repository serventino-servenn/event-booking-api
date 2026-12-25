package com.eventbookingapi.controller;


import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventbookingapi.model.Booking;
import com.eventbookingapi.model.User;
import com.eventbookingapi.model.Venue;
import com.eventbookingapi.repository.BookingRepository;
import com.eventbookingapi.repository.UserRepository;
import com.eventbookingapi.repository.VenueRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AvailabilityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private VenueRepository venueRepository;

    @Autowired
    private UserRepository userRepository;

    @AfterEach
    void cleanup() {
        bookingRepository.deleteAll();
    }

    @Test
    void returnsAvailableVenuesWithDynamicQuotesAndExcludesBookedVenues() throws Exception {
        Venue ballroom = venueRepository.findById(1L).orElseThrow();
        User demoUser = userRepository.findByEmail("demo@eventbooking.local").orElseThrow();

        // Book Peachtree Grand Ballroom for Oct 17, 2026 (Saturday)
        LocalDate saturday = LocalDate.of(2026, 10, 17);
        bookingRepository.save(new Booking(ballroom, demoUser, saturday, saturday, 300_000L));

        // Search same Saturday: Peachtree Grand Ballroom should be excluded, Buckhead Rooftop Terrace included with 20% weekend surge (140_000 * 1.20 = 168_000)
        mockMvc.perform(get("/api/venues/available")
                        .param("startDate", "2026-10-17")
                        .param("endDate", "2026-10-17")
                        .param("minCapacity", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", not(hasItem("Peachtree Grand Ballroom"))))
                .andExpect(jsonPath("$[*].name", hasItem("Buckhead Rooftop Terrace")))
                .andExpect(jsonPath("$[0].totalQuoteCents").value(168_000));
    }
}
