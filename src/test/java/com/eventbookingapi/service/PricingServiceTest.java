package com.eventbookingapi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eventbookingapi.model.Venue;
import com.eventbookingapi.pricing.MultiDayDiscountStrategy;
import com.eventbookingapi.pricing.SeasonalRateStrategy;
import com.eventbookingapi.pricing.WeekendSurgeStrategy;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PricingServiceTest {

    private PricingService pricingService;
    private Venue venue;

    @BeforeEach
    void setUp() {
        pricingService = new PricingService(List.of(
                new WeekendSurgeStrategy(),
                new SeasonalRateStrategy(),
                new MultiDayDiscountStrategy()
        ));
        // $1,000.00/day = 100_000 cents
        venue = new Venue("Test Ballroom", "Atlanta, GA", 200, 100_000L);
    }

    @Test
    void offPeakSingleWeekdayChargesExactBaseRate() {
        // Tuesday, Oct 13, 2026 (off-peak, weekday)
        LocalDate date = LocalDate.of(2026, 10, 13);
        long price = pricingService.calculateTotalPriceCents(venue, date, date);

        assertThat(price).isEqualTo(100_000L);
    }

    @Test
    void weekendSingleDayAppliesTwentyPercentSurge() {
        // Saturday, Oct 17, 2026 (off-peak, weekend)
        LocalDate saturday = LocalDate.of(2026, 10, 17);
        long price = pricingService.calculateTotalPriceCents(venue, saturday, saturday);

        assertThat(price).isEqualTo(120_000L);
    }

    @Test
    void peakSeasonAppliesFifteenPercentMultiplier() {
        // Tuesday, July 14, 2026 (peak season, weekday)
        LocalDate julyWeekday = LocalDate.of(2026, 7, 14);
        long price = pricingService.calculateTotalPriceCents(venue, julyWeekday, julyWeekday);

        assertThat(price).isEqualTo(115_000L);
    }

    @Test
    void threeOffPeakWeekdaysApplyTenPercentMultiDayDiscount() {
        // Tue Oct 13 -> Thu Oct 15, 2026 (3 days: 300_000 * 0.90 = 270_000)
        LocalDate start = LocalDate.of(2026, 10, 13);
        LocalDate end = LocalDate.of(2026, 10, 15);
        long price = pricingService.calculateTotalPriceCents(venue, start, end);

        assertThat(price).isEqualTo(270_000L);
    }

    @Test
    void sevenPeakDaysWithWeekendComposeAllStrategiesInOrder() {
        // Mon Jul 13 -> Sun Jul 19, 2026 (7 days, 3 weekend days Fri/Sat/Sun, peak July)
        // Base: 700_000
        // + Weekend surge (3 * 20_000): 760_000
        // + Peak season (* 1.15): 874_000
        // + 7-day discount (* 0.85): 742_900
        LocalDate start = LocalDate.of(2026, 7, 13);
        LocalDate end = LocalDate.of(2026, 7, 19);
        long price = pricingService.calculateTotalPriceCents(venue, start, end);

        assertThat(price).isEqualTo(742_900L);
    }

    @Test
    void endDateBeforeStartDateThrowsIllegalArgumentException() {
        LocalDate start = LocalDate.of(2026, 10, 15);
        LocalDate end = LocalDate.of(2026, 10, 14);

        assertThatThrownBy(() -> pricingService.calculateTotalPriceCents(venue, start, end))
                .isInstanceOf(IllegalArgumentException.class);
    }
}

