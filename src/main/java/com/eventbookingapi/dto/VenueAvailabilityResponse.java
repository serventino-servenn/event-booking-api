package com.eventbookingapi.dto;

public record VenueAvailabilityResponse(
        Long venueId,
        String name,
        String location,
        int capacity,
        long baseRateCents,
        long totalQuoteCents,
        boolean available
) {}

