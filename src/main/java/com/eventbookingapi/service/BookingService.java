package com.eventbookingapi.service;

import com.eventbookingapi.dto.BookingRequest;
import com.eventbookingapi.dto.BookingResponse;
import com.eventbookingapi.dto.VenueOccupancyResponse;
import com.eventbookingapi.event.BookingConfirmedEvent;
import com.eventbookingapi.model.Booking;
import com.eventbookingapi.model.BookingStatus;
import com.eventbookingapi.model.User;
import com.eventbookingapi.model.Venue;
import com.eventbookingapi.repository.BookingRepository;
import com.eventbookingapi.repository.UserRepository;
import com.eventbookingapi.repository.VenueRepository;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.context.ApplicationEventPublisher;





@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final VenueRepository venueRepository;
    private final UserRepository userRepository;
    private final PricingService pricingService;
    private final ApplicationEventPublisher eventPublisher;


    @Transactional
    public BookingResponse createBooking(String userEmail, BookingRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "endDate cannot be before startDate");
        }

        Venue venue = venueRepository.findByIdForUpdate(request.venueId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Venue not found: " + request.venueId()));

        boolean conflict = bookingRepository.existsOverlappingConfirmedBooking(
                venue.getId(), request.startDate(), request.endDate());

        if (conflict) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Venue is already booked for the selected dates"
            );
        }

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        long totalPriceCents = pricingService.calculateTotalPriceCents(
                venue, request.startDate(), request.endDate());

        Booking booking = new Booking(venue, user, request.startDate(), request.endDate(), totalPriceCents);
        Booking saved = bookingRepository.save(booking);

        eventPublisher.publishEvent(new BookingConfirmedEvent(
                saved.getId(),
                user.getEmail(),
                venue.getName(),
                saved.getStartDate(),
                saved.getEndDate(),
                saved.getTotalPriceCents()
        ));

        return BookingResponse.from(saved);


    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings(String userEmail) {
        return bookingRepository.findAllByUserEmailWithDetails(userEmail).stream()
                .map(BookingResponse::from)
                .toList();
    }

    @Transactional
    public BookingResponse cancelBooking(Long bookingId, String userEmail) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found: " + bookingId));

        if (!booking.getUser().getEmail().equalsIgnoreCase(userEmail)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only cancel your own bookings");
        }

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Booking is already cancelled");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public List<VenueOccupancyResponse> getSystemOccupancy() {
        List<Venue> allVenues = venueRepository.findAll();
        Map<Long, List<Booking>> confirmedByVenue = bookingRepository.findAllByStatus(BookingStatus.CONFIRMED)
                .stream()
                .collect(Collectors.groupingBy(b -> b.getVenue().getId()));

        return allVenues.stream()
                .map(venue -> {
                    List<Booking> venueBookings = confirmedByVenue.getOrDefault(venue.getId(), List.of());
                    long bookedDays = venueBookings.stream()
                            .mapToLong(b -> ChronoUnit.DAYS.between(b.getStartDate(), b.getEndDate()) + 1)
                            .sum();
                    long revenueCents = venueBookings.stream()
                            .mapToLong(Booking::getTotalPriceCents)
                            .sum();

                    return new VenueOccupancyResponse(
                            venue.getId(),
                            venue.getName(),
                            venue.getLocation(),
                            venue.getCapacity(),
                            venueBookings.size(),
                            bookedDays,
                            revenueCents
                    );
                })
                .toList();
    }
}
