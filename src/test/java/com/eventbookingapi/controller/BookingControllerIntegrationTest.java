package com.eventbookingapi.controller;


import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventbookingapi.repository.BookingRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class BookingControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BookingRepository bookingRepository;

    @AfterEach
    void cleanup() {
        bookingRepository.deleteAll();
    }

    private String getDemoUserToken() throws Exception {
        String loginBody = """
                { "email": "demo@eventbooking.local", "password": "Password123!" }
                """;
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("token").asText();
    }

    @Test
    void createBookingSucceedsAndRejectsOverlappingDatesWith409() throws Exception {
        String token = getDemoUserToken();

        // Pick a future Tuesday so test never fails on @FutureOrPresent regardless of current date
        LocalDate startDate = LocalDate.now().plusMonths(2);
        LocalDate endDate = startDate.plusDays(1);

        String payload = """
                {
                  "venueId": 1,
                  "startDate": "%s",
                  "endDate": "%s"
                }
                """.formatted(startDate, endDate);

        // First booking succeeds -> 201 Created
        mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.venueId").value(1))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.totalPriceCents").isNumber());

        // Overlapping booking on same venue -> 409 Conflict
        String overlappingPayload = """
                {
                  "venueId": 1,
                  "startDate": "%s",
                  "endDate": "%s"
                }
                """.formatted(endDate, endDate.plusDays(1));

        mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(overlappingPayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Venue is already booked for the selected dates"));
    }
}
