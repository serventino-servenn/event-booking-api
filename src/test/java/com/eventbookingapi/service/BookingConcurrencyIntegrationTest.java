package com.eventbookingapi.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.eventbookingapi.dto.BookingRequest;
import com.eventbookingapi.dto.BookingResponse;
import com.eventbookingapi.repository.BookingRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
class BookingConcurrencyIntegrationTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private BookingRepository bookingRepository;

    @BeforeEach
    void setUp() {
        bookingRepository.deleteAll();
    }

    @AfterEach
    void cleanup() {
        bookingRepository.deleteAll();
    }

    @Test
    void simultaneousBookingsForSameVenueAndDatesAllowOnlyOneSuccess() throws Exception {
        int concurrentRequests = 15;
        Long venueId = 1L;
        LocalDate startDate = LocalDate.now().plusMonths(5);
        LocalDate endDate = startDate.plusDays(2);

        CountDownLatch readyLatch = new CountDownLatch(concurrentRequests);
        CountDownLatch startLatch = new CountDownLatch(1);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);
        List<Throwable> unexpectedErrors = new ArrayList<>();

        try (ExecutorService executor = Executors.newFixedThreadPool(concurrentRequests)) {
            List<Callable<Void>> tasks = new ArrayList<>();

            for (int i = 0; i < concurrentRequests; i++) {
                tasks.add(() -> {
                    readyLatch.countDown();
                    // Wait until all 15 threads are ready at the starting gate
                    startLatch.await(10, TimeUnit.SECONDS);

                    try {
                        BookingResponse response = bookingService.createBooking(
                                "demo@eventbooking.local",
                                new BookingRequest(venueId, startDate, endDate)
                        );
                        if (response != null && response.id() != null) {
                            successCount.incrementAndGet();
                        }
                    } catch (ResponseStatusException ex) {
                        if (ex.getStatusCode() == HttpStatus.CONFLICT) {
                            conflictCount.incrementAndGet();
                        } else {
                            synchronized (unexpectedErrors) {
                                unexpectedErrors.add(ex);
                            }
                        }
                    } catch (Throwable t) {
                        synchronized (unexpectedErrors) {
                            unexpectedErrors.add(t);
                        }
                    }
                    return null;
                });
            }

            List<Future<Void>> futures = tasks.stream()
                    .map(executor::submit)
                    .toList();

            // Wait for all worker threads to reach the starting gate, then release simultaneously
            assertThat(readyLatch.await(10, TimeUnit.SECONDS)).isTrue();
            startLatch.countDown();

            for (Future<Void> future : futures) {
                future.get(15, TimeUnit.SECONDS);
            }
        }

        assertThat(unexpectedErrors).isEmpty();
        assertThat(successCount.get()).isEqualTo(1);
        assertThat(conflictCount.get()).isEqualTo(concurrentRequests - 1);
        assertThat(bookingRepository.count()).isEqualTo(1L);
    }
}

