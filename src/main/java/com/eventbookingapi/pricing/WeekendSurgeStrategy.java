package com.eventbookingapi.pricing;

import java.time.DayOfWeek;
import java.util.Set;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class WeekendSurgeStrategy implements PricingStrategy {

    private static final Set<DayOfWeek> WEEKEND_DAYS = Set.of(
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY,
            DayOfWeek.SUNDAY
    );

    @Override
    public long apply(long currentTotalCents, PricingContext context) {
        long weekendDays = context.startDate()
                .datesUntil(context.endDate().plusDays(1))
                .filter(date -> WEEKEND_DAYS.contains(date.getDayOfWeek()))
                .count();

        if (weekendDays == 0) {
            return currentTotalCents;
        }

        // Add a 20% surcharge per weekend day based on the venue's daily base rate
        long surgePerWeekendDay = Math.round(context.baseRateCents() * 0.20);
        return currentTotalCents + (weekendDays * surgePerWeekendDay);
    }
}

