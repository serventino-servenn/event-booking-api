package com.eventbookingapi.pricing;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(3)
public class MultiDayDiscountStrategy implements PricingStrategy {

    @Override
    public long apply(long currentTotalCents, PricingContext context) {
        long days = context.totalDays();
        if (days >= 7) {
            return Math.round(currentTotalCents * 0.85);
        }
        if (days >= 3) {
            return Math.round(currentTotalCents * 0.90);
        }
        return currentTotalCents;
    }
}

