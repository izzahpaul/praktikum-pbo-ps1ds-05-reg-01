package com.sakuraonsen.model;

import com.sakuraonsen.pricing.RegularPricing;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class DateRangeAndValidationTest {

    private static final LocalDate BASE_DATE = LocalDate.of(2026, 12, 15);

    @Test
    void dateRangeOverlapsDetectsPartialContainedAndIdentical() {
        DateRange base = new DateRange(BASE_DATE, BASE_DATE.plusDays(4)); // 15..19

        assertTrue(base.overlaps(new DateRange(BASE_DATE.plusDays(2), BASE_DATE.plusDays(6)))); // partial right
        assertTrue(base.overlaps(new DateRange(BASE_DATE.minusDays(2), BASE_DATE.plusDays(2)))); // partial left
        assertTrue(base.overlaps(new DateRange(BASE_DATE.plusDays(1), BASE_DATE.plusDays(3)))); // contained
        assertTrue(base.overlaps(new DateRange(BASE_DATE, BASE_DATE.plusDays(4)))); // identical
    }

    @Test
    void dateRangeAllowsBackToBackAdjacentStays() {
        DateRange first = new DateRange(BASE_DATE, BASE_DATE.plusDays(2)); // 15..17
        DateRange second = new DateRange(BASE_DATE.plusDays(2), BASE_DATE.plusDays(5)); // 17..20

        assertFalse(first.overlaps(second));
        assertFalse(second.overlaps(first));
        assertFalse(first.overlaps(null));
    }

    @Test
    void dateRangeRejectsCheckOutBeforeOrEqualCheckIn() {
        assertThrows(IllegalArgumentException.class, () -> new DateRange(BASE_DATE, BASE_DATE));
        assertThrows(IllegalArgumentException.class, () -> new DateRange(BASE_DATE, BASE_DATE.minusDays(1)));
        assertThrows(IllegalArgumentException.class, () -> new DateRange(null, BASE_DATE));
    }

    @Test
    void dateRangeNightsAndIncludesNightWorkAccurately() {
        DateRange range = new DateRange(BASE_DATE, BASE_DATE.plusDays(3));
        assertEquals(3, range.nights());
        assertEquals(3, range.eachNight().size());
        assertTrue(range.includesNight(BASE_DATE));
        assertTrue(range.includesNight(BASE_DATE.plusDays(2)));
        assertFalse(range.includesNight(BASE_DATE.plusDays(3)));
    }

    @Test
    void roomRejectsNegativePriceAndSupportsPolymorphicAmenities() {
        assertThrows(IllegalArgumentException.class,
                () -> new StandardRoom(1L, "101", new BigDecimal("-1000"), 2, RoomStatus.AVAILABLE));
        assertThrows(IllegalArgumentException.class,
                () -> new Suite(2L, "301", new BigDecimal("1850000"), 4, RoomStatus.AVAILABLE, 0, true));

        Room standard = new StandardRoom(1L, "101", new BigDecimal("650000"), 2, RoomStatus.AVAILABLE);
        Room deluxe = new DeluxeRoom(2L, "201", new BigDecimal("1050000"), 3, RoomStatus.AVAILABLE);
        Room suite = new Suite(3L, "301", new BigDecimal("1850000"), 4, RoomStatus.AVAILABLE, 2, true);

        assertEquals("Standard", standard.getRoomType());
        assertEquals("Deluxe", deluxe.getRoomType());
        assertEquals("Suite", suite.getRoomType());
        assertFalse(standard.getAmenities().isEmpty());
        assertTrue(suite.getAmenities().stream().anyMatch(a -> a.contains("Lounge")));
    }

    @Test
    void bookingStatusTransitionsEnforceLifecycleRules() {
        Receptionist receptionist = new Receptionist(1L, "rina", "hash", "Rina Takahashi");
        Customer customer = new Customer(1L, "Ananda", "3302110405950001", "081234567801", "a@mail.id", "");
        Room room = new StandardRoom(1L, "101", new BigDecimal("650000"), 2, RoomStatus.AVAILABLE);
        Booking booking = new Booking("SO-001", customer, room,
                new DateRange(BASE_DATE, BASE_DATE.plusDays(2)), 2,
                new RegularPricing(), receptionist, LocalDateTime.now());

        // Check-in sebelum tanggal kedatangan ditolak
        assertThrows(IllegalStateException.class, () -> booking.checkIn(BASE_DATE.minusDays(1)));

        booking.checkIn(BASE_DATE);
        assertEquals(BookingStatus.CHECKED_IN, booking.getStatus());
        assertEquals(RoomStatus.OCCUPIED, room.getStatus());

        // Tidak boleh cancel setelah check-in
        assertThrows(IllegalStateException.class, () -> booking.cancel("Berubah pikiran"));

        booking.checkOut();
        assertEquals(BookingStatus.CHECKED_OUT, booking.getStatus());
        assertEquals(RoomStatus.CLEANING, room.getStatus());

        // Tidak boleh transisi lagi setelah CHECKED_OUT
        assertThrows(IllegalStateException.class, () -> booking.checkIn(BASE_DATE));
    }

    @Test
    void bookingCancelRequiresReasonAndConfirmedStatus() {
        Receptionist receptionist = new Receptionist(1L, "rina", "hash", "Rina Takahashi");
        Customer customer = new Customer(1L, "Ananda", "3302110405950001", "081234567801", "a@mail.id", "");
        Room room = new StandardRoom(1L, "101", new BigDecimal("650000"), 2, RoomStatus.AVAILABLE);
        Booking booking = new Booking("SO-002", customer, room,
                new DateRange(BASE_DATE, BASE_DATE.plusDays(2)), 2,
                new RegularPricing(), receptionist, LocalDateTime.now());

        assertThrows(IllegalArgumentException.class, () -> booking.cancel("   "));
        booking.cancel("Tamu membatalkan perjalanan");
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        assertEquals("Tamu membatalkan perjalanan", booking.getCancelReason());
        assertThrows(IllegalStateException.class, () -> booking.checkIn(BASE_DATE));
    }
}
