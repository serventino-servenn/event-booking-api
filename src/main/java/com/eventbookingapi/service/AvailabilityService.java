package com.eventbookingapi.service;


import com.eventbookingapi.dto.VenueAvailabilityResponse;
import com.eventbookingapi.model.Venue;
import com.eventbookingapi.repository.BookingRepository;
import com.eventbookingapi.repository.VenueRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AvailabilityService {

    private final VenueRepository venueRepository;
    private final BookingRepository bookingRepository;
    private final PricingService pricingService;

    public List<VenueAvailabilityResponse> searchAvailableVenues(
            LocalDate startDate,
            LocalDate endDate,
            Integer minCapacity) {

        if (endDate.isBefore(startDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "endDate cannot be before startDate");
        }

        List<Venue> candidates = venueRepository.findAll().stream()
                .filter(v -> minCapacity == null || v.getCapacity() >= minCapacity)
                .toList();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<CompletableFuture<VenueAvailabilityResponse>> futures = candidates.stream()
                    .map(venue -> CompletableFuture.supplyAsync(
                            () -> evaluateVenue(venue, startDate, endDate),
                            executor))
                    .toList();

            return futures.stream()
                    .map(CompletableFuture::join)
                    .filter(VenueAvailabilityResponse::available)
                    .toList();
        }
    }

    private VenueAvailabilityResponse evaluateVenue(Venue venue, LocalDate startDate, LocalDate endDate) {
        boolean hasOverlap = bookingRepository.existsOverlappingConfirmedBooking(
                venue.getId(), startDate, endDate);
        long quoteCents = pricingService.calculateTotalPriceCents(venue, startDate, endDate);

        return new VenueAvailabilityResponse(
                venue.getId(),
                venue.getName(),
                venue.getLocation(),
                venue.getCapacity(),
                venue.getBaseRateCents(),
                quoteCents,
                !hasOverlap
        );
    }
}

