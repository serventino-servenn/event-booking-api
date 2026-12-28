package com.eventbookingapi.exception;



import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
class GlobalExceptionHandlerIntegrationTest {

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

    private String loginAs(String email) throws Exception {
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "password": "Password123!" }
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("token").asText();
    }

    @Test
    void returns400WithFieldErrorsOnInvalidVenuePayload() throws Exception {
        String adminToken = loginAs("admin@eventbooking.local");

        String invalidVenue = """
                {
                  "name": "",
                  "location": "Atlanta, GA",
                  "capacity": 0,
                  "baseRateCents": -100
                }
                """;

        mockMvc.perform(post("/api/venues")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidVenue))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.name").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.capacity").isNotEmpty());
    }

    @Test
    void returns404WhenVenueDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/venues/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void returns409WhenCancellingAlreadyCancelledBooking() throws Exception {
        String userToken = loginAs("demo@eventbooking.local");
        LocalDate start = LocalDate.now().plusMonths(6);

        String created = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "venueId": 1, "startDate": "%s", "endDate": "%s" }
                                """.formatted(start, start)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        long bookingId = objectMapper.readTree(created).get("id").asLong();

        // First cancel succeeds -> 200
        mockMvc.perform(patch("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk());

        // Second cancel fails -> 409 Conflict
        mockMvc.perform(patch("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Booking is already cancelled"));
    }
}

