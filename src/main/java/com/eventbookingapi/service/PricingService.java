package com.eventbookingapi.service;

import com.eventbookingapi.model.Venue;
import com.eventbookingapi.pricing.PricingContext;
import com.eventbookingapi.pricing.PricingStrategy;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PricingService {

    private final List<PricingStrategy> strategies;

    public long calculateTotalPriceCents(Venue venue, LocalDate startDate, LocalDate endDate) {
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("endDate cannot be before startDate");
        }

        PricingContext context = new PricingContext(venue.getBaseRateCents(), startDate, endDate);
        long totalCents = venue.getBaseRateCents() * context.totalDays();

        for (PricingStrategy strategy : strategies) {
            totalCents = strategy.apply(totalCents, context);
        }
        return totalCents;
    }
}

