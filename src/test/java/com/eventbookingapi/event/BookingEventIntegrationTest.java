package com.eventbookingapi.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventbookingapi.repository.BookingRepository;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class BookingEventIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private BookingNotificationListener notificationListener;

    @BeforeEach
    void setUp() {
        notificationListener.clearNotifications();
        bookingRepository.deleteAll();
    }

    @AfterEach
    void cleanup() {
        notificationListener.clearNotifications();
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
    void confirmedBookingPublishesAsyncPostCommitNotification() throws Exception {
        String token = getDemoUserToken();
        LocalDate startDate = LocalDate.now().plusMonths(4);
        LocalDate endDate = startDate.plusDays(1);

        String payload = """
                {
                  "venueId": 1,
                  "startDate": "%s",
                  "endDate": "%s"
                }
                """.formatted(startDate, endDate);

        String responseJson = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        long createdBookingId = objectMapper.readTree(responseJson).get("id").asLong();

        // Wait up to 3 seconds for the @Async AFTER_COMMIT listener to deliver this exact booking's event
        Awaitility.await()
                .atMost(Duration.ofSeconds(3))
                .untilAsserted(() -> {
                    List<BookingConfirmedEvent> matching = notificationListener.getSentNotifications().stream()
                            .filter(e -> e.bookingId().equals(createdBookingId))
                            .toList();

                    assertThat(matching).hasSize(1);
                    BookingConfirmedEvent event = matching.getFirst();
                    assertThat(event.userEmail()).isEqualTo("demo@eventbooking.local");
                    assertThat(event.venueName()).isEqualTo("Peachtree Grand Ballroom");
                });
    }
}
