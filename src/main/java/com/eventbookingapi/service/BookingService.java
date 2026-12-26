package com.eventbookingapi.service;


import com.eventbookingapi.dto.BookingRequest;
import com.eventbookingapi.dto.BookingResponse;
import com.eventbookingapi.model.Booking;
import com.eventbookingapi.model.User;
import com.eventbookingapi.model.Venue;
import com.eventbookingapi.repository.BookingRepository;
import com.eventbookingapi.repository.UserRepository;
import com.eventbookingapi.repository.VenueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final VenueRepository venueRepository;
    private final UserRepository userRepository;
    private final PricingService pricingService;

    @Transactional
    public BookingResponse createBooking(String userEmail, BookingRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "endDate cannot be before startDate");
        }

        // Acquire pessimistic row lock (SELECT ... FOR UPDATE) on the target Venue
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

        return BookingResponse.from(saved);
    }
}

