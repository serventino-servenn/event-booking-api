package com.eventbookingapi.dto;


import com.eventbookingapi.model.Booking;
import com.eventbookingapi.model.BookingStatus;
import java.time.Instant;
import java.time.LocalDate;

public record BookingResponse(
        Long id,
        Long venueId,
        String venueName,
        String userEmail,
        LocalDate startDate,
        LocalDate endDate,
        long totalPriceCents,
        BookingStatus status,
        Instant createdAt
) {
    public static BookingResponse from(Booking booking) {
        return new BookingResponse(
                booking.getId(),
                booking.getVenue().getId(),
                booking.getVenue().getName(),
                booking.getUser().getEmail(),
                booking.getStartDate(),
                booking.getEndDate(),
                booking.getTotalPriceCents(),
                booking.getStatus(),
                booking.getCreatedAt()
        );
    }
}

