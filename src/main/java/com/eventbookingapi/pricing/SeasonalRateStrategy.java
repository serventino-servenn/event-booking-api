package com.eventbookingapi.pricing;

import java.time.Month;
import java.util.Set;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class SeasonalRateStrategy implements PricingStrategy {

    private static final Set<Month> PEAK_MONTHS = Set.of(
            Month.JUNE,
            Month.JULY,
            Month.AUGUST,
            Month.DECEMBER
    );

    @Override
    public long apply(long currentTotalCents, PricingContext context) {
        boolean touchesPeakSeason = context.startDate()
                .datesUntil(context.endDate().plusDays(1))
                .anyMatch(date -> PEAK_MONTHS.contains(date.getMonth()));

        if (!touchesPeakSeason) {
            return currentTotalCents;
        }

        return Math.round(currentTotalCents * 1.15);
    }
}

