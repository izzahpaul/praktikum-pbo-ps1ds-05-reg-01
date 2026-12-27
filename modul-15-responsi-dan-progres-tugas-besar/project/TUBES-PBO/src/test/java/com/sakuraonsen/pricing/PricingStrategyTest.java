package com.sakuraonsen.pricing;

import com.sakuraonsen.model.Booking;
import com.sakuraonsen.model.Customer;
import com.sakuraonsen.model.DateRange;
import com.sakuraonsen.model.Receptionist;
import com.sakuraonsen.model.Room;
import com.sakuraonsen.model.RoomStatus;
import com.sakuraonsen.model.StandardRoom;
import com.sakuraonsen.model.Suite;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PricingStrategyTest {

    @Test
    void regularPricingMultipliesBasePriceByNightsAndMatchesBreakdown() {
        PricingStrategy regular = new RegularPricing();
        Room room = new StandardRoom(1L, "101", new BigDecimal("650000"), 2, RoomStatus.AVAILABLE);
        DateRange range = new DateRange(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 17)); // 3 malam

        BigDecimal total = regular.calculatePrice(room, range);
        List<NightlyPrice> breakdown = regular.calculateBreakdown(room, range);

        assertEquals(new BigDecimal("1950000"), total);
        assertEquals(3, breakdown.size());
        assertEquals(total, breakdown.stream().map(NightlyPrice::finalPrice).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    @Test
    void weekendPricingAppliesMultiplierOnlyOnSaturdayAndSunday() {
        PricingStrategy weekend = new WeekendPricing(new BigDecimal("1.20"));
        Room room = new StandardRoom(1L, "101", new BigDecimal("650000"), 2, RoomStatus.AVAILABLE);
        // 2026-12-11 adalah Jumat, 2026-12-12 Sabtu, 2026-12-13 Minggu
        DateRange range = new DateRange(LocalDate.of(2026, 12, 11), LocalDate.of(2026, 12, 14));

        List<NightlyPrice> breakdown = weekend.calculateBreakdown(room, range);
        BigDecimal total = weekend.calculatePrice(room, range);

        // Jumat: 650000, Sabtu: 780000, Minggu: 780000 => 2.210.000
        assertEquals(new BigDecimal("650000"), breakdown.get(0).finalPrice());
        assertEquals(new BigDecimal("780000"), breakdown.get(1).finalPrice());
        assertEquals(new BigDecimal("780000"), breakdown.get(2).finalPrice());
        assertEquals(new BigDecimal("2210000"), total);
    }

    @Test
    void discountPricingAppliesTenPercentForThreeOrMoreNights() {
        PricingStrategy discount = new DiscountPricing(new BigDecimal("0.10"), 3);
        Room room = new StandardRoom(1L, "101", new BigDecimal("650000"), 2, RoomStatus.AVAILABLE);

        // 2 malam -> tidak dapat diskon
        DateRange shortStay = new DateRange(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 16));
        assertEquals(new BigDecimal("1300000"), discount.calculatePrice(room, shortStay));

        // 3 malam -> 650000 * 0.90 = 585000 per malam => 1.755.000
        DateRange longStay = new DateRange(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 17));
        BigDecimal total = discount.calculatePrice(room, longStay);
        List<NightlyPrice> breakdown = discount.calculateBreakdown(room, longStay);

        assertEquals(new BigDecimal("1755000"), total);
        assertEquals(total, breakdown.stream().map(NightlyPrice::finalPrice).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    @Test
    void polymorphicComparisonSuiteWeekendDiffersFromStandardRegular() {
        DateRange fridayNight = new DateRange(LocalDate.of(2026, 12, 11), LocalDate.of(2026, 12, 12));
        Room standard = new StandardRoom(1L, "101", new BigDecimal("650000"), 2, RoomStatus.AVAILABLE);
        Room suite = new Suite(2L, "301", new BigDecimal("1850000"), 4, RoomStatus.AVAILABLE, 2, true);
        Customer customer = new Customer(1L, "Ananda", "3302110405950001", "081234567801", "", "");
        Receptionist receptionist = new Receptionist(1L, "rina", "hash", "Rina Takahashi");

        Booking standardBooking = new Booking("SO-STD", customer, standard, fridayNight, 2,
                new RegularPricing(), receptionist, LocalDateTime.now());
        Booking suiteBooking = new Booking("SO-STE", customer, suite, fridayNight, 2,
                new WeekendPricing(new BigDecimal("1.20")), receptionist, LocalDateTime.now());

        assertNotEquals(standardBooking.calculateTotal(), suiteBooking.calculateTotal());
        assertEquals(new BigDecimal("650000"), standardBooking.calculateTotal());
        assertEquals(new BigDecimal("1850000"), suiteBooking.calculateTotal());
    }

    @Test
    void invalidPricingParametersAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new WeekendPricing(new BigDecimal("0.9")));
        assertThrows(IllegalArgumentException.class, () -> new DiscountPricing(new BigDecimal("1.0"), 3));
        assertThrows(IllegalArgumentException.class, () -> new DiscountPricing(new BigDecimal("0.10"), 0));
        assertThrows(IllegalArgumentException.class, () -> new RegularPricing().calculatePrice(null, null));
    }
}
