package com.eventbookingapi.dto;

public record VenueOccupancyResponse(
        Long  venueId,
        String venueName,
        String location,
        int capacity,
        long confirmedBookingsCount,
        long totalBookedDays,
        long confirmedRevenueCents
) {}

