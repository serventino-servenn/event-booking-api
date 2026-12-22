package com.eventbookingapi.pricing;

public interface PricingStrategy {
    long apply(long currentTotalCents, PricingContext context);
}

