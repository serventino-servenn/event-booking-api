package com.eventbookingapi.event;


import java.time.LocalDate;

public record BookingConfirmedEvent(
        Long bookingId,
        String userEmail,
        String venueName,
        LocalDate startDate,
        LocalDate endDate,
        long totalPriceCents
) {}

