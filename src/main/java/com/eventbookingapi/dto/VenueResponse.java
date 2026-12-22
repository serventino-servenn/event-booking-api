package com.eventbookingapi.dto;

import com.eventbookingapi.model.Venue;
import java.time.Instant;

public record VenueResponse(
        Long id,
        String name,
        String location,
        int capacity,
        long baseRateCents,
        Instant createdAt
) {
    public static VenueResponse from(Venue venue) {
        return new VenueResponse(
                venue.getId(),
                venue.getName(),
                venue.getLocation(),
                venue.getCapacity(),
                venue.getBaseRateCents(),
                venue.getCreatedAt()
        );
    }
}

