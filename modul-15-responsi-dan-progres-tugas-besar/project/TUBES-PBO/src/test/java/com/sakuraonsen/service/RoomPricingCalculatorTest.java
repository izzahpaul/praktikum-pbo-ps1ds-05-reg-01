package com.sakuraonsen.service;

import com.sakuraonsen.model.DateRange;
import com.sakuraonsen.model.Room;
import com.sakuraonsen.model.RoomStatus;
import com.sakuraonsen.model.StandardRoom;
import com.sakuraonsen.pricing.NightlyPrice;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RoomPricingCalculatorTest {

    private final RoomPricingCalculator calculator = new RoomPricingCalculator(new PricingConfiguration(
            new BigDecimal("1500000"),
            new BigDecimal("2500000"),
            new BigDecimal("5000000"),
            new BigDecimal("20")
    ));
    private final Room standardRoom = new StandardRoom(
            1L, "101", new BigDecimal("1500000"), 2, RoomStatus.AVAILABLE);

    @Test
    void calculatesAllRequiredWeekdayAndWeekendDiscountCases() {
        DateRange weekday = new DateRange(LocalDate.of(2026, 12, 24), LocalDate.of(2026, 12, 25));
        DateRange weekend = new DateRange(LocalDate.of(2026, 12, 26), LocalDate.of(2026, 12, 27));

        assertEquals(new BigDecimal("1500000"), total(weekday, "0"));
        assertEquals(new BigDecimal("1350000"), total(weekday, "10"));
        assertEquals(new BigDecimal("1200000"), total(weekday, "20"));
        assertEquals(new BigDecimal("1800000"), total(weekend, "0"));
        assertEquals(new BigDecimal("1620000"), total(weekend, "10"));
        assertEquals(new BigDecimal("1440000"), total(weekend, "20"));
    }

    @Test
    void calculatesEachNightForFridayThroughSundayAndSumsLatestQuote() {
        DateRange stay = new DateRange(LocalDate.of(2026, 12, 25), LocalDate.of(2026, 12, 27));
        List<NightlyPrice> breakdown = calculator.calculateBreakdown(standardRoom, stay, new BigDecimal("10"));

        assertEquals(new BigDecimal("1350000"), breakdown.get(0).finalPrice());
        assertEquals(new BigDecimal("1620000"), breakdown.get(1).finalPrice());
        assertEquals(new BigDecimal("2970000"),
                breakdown.stream().map(NightlyPrice::finalPrice).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    @Test
    void acceptsZeroAndFullDiscountButRejectsValuesOutsideTheAllowedRange() {
        DateRange oneNight = new DateRange(LocalDate.of(2026, 12, 24), LocalDate.of(2026, 12, 25));
        assertEquals(BigDecimal.ZERO, total(oneNight, "100"));
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculateBreakdown(standardRoom, oneNight, new BigDecimal("-0.01")));
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculateBreakdown(standardRoom, oneNight, new BigDecimal("100.01")));
    }

    private BigDecimal total(DateRange range, String discountPercent) {
        return calculator.calculateTotal(standardRoom, range, new BigDecimal(discountPercent));
    }
}
