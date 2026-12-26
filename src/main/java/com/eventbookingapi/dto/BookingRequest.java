package com.eventbookingapi.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record BookingRequest(
        @NotNull(message = "venueId is required") Long venueId,
        @NotNull(message = "startDate is required") @FutureOrPresent(message = "startDate cannot be in the past") LocalDate startDate,
        @NotNull(message = "endDate is required") @FutureOrPresent(message = "endDate cannot be in the past") LocalDate endDate
) {}

