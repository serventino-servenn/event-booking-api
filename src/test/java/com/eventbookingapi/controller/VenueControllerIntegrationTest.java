package com.eventbookingapi.controller;


import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class VenueControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String loginAndGetToken(String email, String password) throws Exception {
        String body = """
                { "email": "%s", "password": "%s" }
                """.formatted(email, password);
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("token").asText();
    }

    @Test
    void publicCanBrowseSeededVenues() throws Exception {
        mockMvc.perform(get("/api/venues"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(3)));

        mockMvc.perform(get("/api/venues/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Peachtree Grand Ballroom"));
    }

    @Test
    void regularUserCannotCreateVenue_adminCanCreateAndUpdate() throws Exception {
        String userToken = loginAndGetToken("demo@eventbooking.local", "Password123!");
        String adminToken = loginAndGetToken("admin@eventbooking.local", "Password123!");

        String newVenue = """
                {
                  "name": "Savannah Harbor Pavilion",
                  "location": "Savannah, GA",
                  "capacity": 200,
                  "baseRateCents": 180000
                }
                """;

        // ROLE_USER is forbidden
        mockMvc.perform(post("/api/venues")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newVenue))
                .andExpect(status().isForbidden());

        // ROLE_ADMIN creates venue -> 201
        String createdJson = mockMvc.perform(post("/api/venues")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newVenue))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Savannah Harbor Pavilion"))
                .andReturn().getResponse().getContentAsString();

        long createdId = objectMapper.readTree(createdJson).get("id").asLong();

        // ROLE_ADMIN updates venue -> 200
        String updatedVenue = """
                {
                  "name": "Savannah Harbor Pavilion Updated",
                  "location": "Savannah, GA",
                  "capacity": 250,
                  "baseRateCents": 195000
                }
                """;

        mockMvc.perform(put("/api/venues/" + createdId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatedVenue))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capacity").value(250));
    }
}
