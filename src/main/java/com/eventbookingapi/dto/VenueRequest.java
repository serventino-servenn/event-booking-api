package com.eventbookingapi.dto;


import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record VenueRequest(
        @NotBlank(message = "Venue name is required") String name,
        @NotBlank(message = "Location is required") String location,
        @Positive(message = "Capacity must be greater than 0") int capacity,
        @Min(value = 0, message = "Base rate cannot be negative") long baseRateCents
) {}

