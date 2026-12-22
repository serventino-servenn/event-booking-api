package com.eventbookingapi.pricing;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public record PricingContext(
        long baseRateCents,
        LocalDate startDate,
        LocalDate endDate
) {
    public long totalDays() {
        // Inclusive date range 
        return ChronoUnit.DAYS.between(startDate, endDate) + 1;
    }
}
