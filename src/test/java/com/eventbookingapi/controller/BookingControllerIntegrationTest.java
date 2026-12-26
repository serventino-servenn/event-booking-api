package com.eventbookingapi.controller;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.eventbookingapi.repository.BookingRepository;
import com.eventbookingapi.repository.UserRepository;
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

    @Autowired
    private UserRepository userRepository;

    @AfterEach
    void cleanup() {
        bookingRepository.deleteAll();
        userRepository.findByEmail("otheruser@example.com").ifPresent(userRepository::delete);
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        String loginBody = """
                { "email": "%s", "password": "%s" }
                """.formatted(email, password);
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("token").asText();
    }

    @Test
    void createBookingSucceedsAndRejectsOverlappingDatesWith409() throws Exception {
        String token = loginAndGetToken("demo@eventbooking.local", "Password123!");
        LocalDate startDate = LocalDate.now().plusMonths(2);
        LocalDate endDate = startDate.plusDays(1);

        String payload = """
                {
                  "venueId": 1,
                  "startDate": "%s",
                  "endDate": "%s"
                }
                """.formatted(startDate, endDate);

        mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.venueId").value(1))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.totalPriceCents").isNumber());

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

    @Test
    void userHistoryCancellationOwnershipAndAdminOccupancyFlow() throws Exception {
        String demoToken = loginAndGetToken("demo@eventbooking.local", "Password123!");
        String adminToken = loginAndGetToken("admin@eventbooking.local", "Password123!");

        LocalDate startDate = LocalDate.now().plusMonths(3);
        LocalDate endDate = startDate.plusDays(2);

        String payload = """
                {
                  "venueId": 2,
                  "startDate": "%s",
                  "endDate": "%s"
                }
                """.formatted(startDate, endDate);

        String createdJson = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + demoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        long bookingId = objectMapper.readTree(createdJson).get("id").asLong();

        // 1. User sees booking in GET /api/bookings/me
        mockMvc.perform(get("/api/bookings/me")
                        .header("Authorization", "Bearer " + demoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(bookingId))
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"));

        // 2. Admin sees occupancy metrics in GET /api/admin/occupancy
        mockMvc.perform(get("/api/admin/occupancy")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$[?(@.venueId == 2)].confirmedBookingsCount").value(1))
                .andExpect(jsonPath("$[?(@.venueId == 2)].totalBookedDays").value(3));

        // 3. Another user cannot cancel demo user's booking -> 403 Forbidden
        String registerOther = """
                { "email": "otheruser@example.com", "password": "Password123!" }
                """;
        String otherJson = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerOther))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String otherToken = objectMapper.readTree(otherJson).get("token").asText();

        mockMvc.perform(patch("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());

        // 4. Owner cancels booking -> 200 OK with status CANCELLED
        mockMvc.perform(patch("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + demoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }
}

