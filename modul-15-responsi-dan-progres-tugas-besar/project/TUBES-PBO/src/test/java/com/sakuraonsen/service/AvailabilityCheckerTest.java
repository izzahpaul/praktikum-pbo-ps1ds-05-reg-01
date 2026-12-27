package com.sakuraonsen.service;

import com.sakuraonsen.model.Booking;
import com.sakuraonsen.model.BookingStatus;
import com.sakuraonsen.model.Customer;
import com.sakuraonsen.model.DateRange;
import com.sakuraonsen.model.DeluxeRoom;
import com.sakuraonsen.model.Receptionist;
import com.sakuraonsen.model.Room;
import com.sakuraonsen.model.RoomStatus;
import com.sakuraonsen.model.StandardRoom;
import com.sakuraonsen.model.Suite;
import com.sakuraonsen.pricing.RegularPricing;
import com.sakuraonsen.repository.BookingRepository;
import com.sakuraonsen.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AvailabilityCheckerTest {

    private RoomRepository roomRepository;
    private BookingRepository bookingRepository;
    private AvailabilityChecker checker;

    private Room stdRoom;
    private Room deluxeRoom;
    private Room suiteMaintenance;
    private Customer customer;
    private Receptionist receptionist;

    private static final LocalDate BASE = LocalDate.of(2026, 12, 15);

    @BeforeEach
    void setUp() {
        roomRepository = new RoomRepository();
        bookingRepository = new BookingRepository();
        checker = new AvailabilityChecker(roomRepository, bookingRepository);

        stdRoom = roomRepository.save(new StandardRoom(null, "101", new BigDecimal("650000"), 2, RoomStatus.AVAILABLE));
        deluxeRoom = roomRepository.save(new DeluxeRoom(null, "201", new BigDecimal("1050000"), 3, RoomStatus.AVAILABLE));
        suiteMaintenance = roomRepository.save(new Suite(null, "301", new BigDecimal("1850000"), 4, RoomStatus.MAINTENANCE, 2, true));

        customer = new Customer(1L, "Ananda", "3302110405950001", "081234567801", "", "");
        receptionist = new Receptionist(1L, "rina", "hash", "Rina Takahashi");

        // Kamar 101 dipesan CONFIRMED 15..18 Des
        bookingRepository.save(new Booking("SO-101", customer, stdRoom,
                new DateRange(BASE, BASE.plusDays(3)), 2, new RegularPricing(),
                receptionist, LocalDateTime.now()));
    }

    @Test
    void overlappingBookingBlocksRoomWhileBackToBackIsAccepted() {
        // Overlap: 16..19 Des ditolak
        assertFalse(checker.isRoomAvailable(stdRoom, new DateRange(BASE.plusDays(1), BASE.plusDays(4)), null));

        // Back-to-back setelahnya: 18..20 Des diterima
        assertTrue(checker.isRoomAvailable(stdRoom, new DateRange(BASE.plusDays(3), BASE.plusDays(5)), null));

        // Back-to-back sebelumnya: 13..15 Des diterima
        assertTrue(checker.isRoomAvailable(stdRoom, new DateRange(BASE.minusDays(2), BASE), null));
    }

    @Test
    void cancelledAndCheckedOutBookingsDoNotBlockRoom() {
        Booking cancelled = Booking.restore("SO-CAN", customer, deluxeRoom,
                new DateRange(BASE, BASE.plusDays(2)), 2, BookingStatus.CANCELLED,
                new RegularPricing(), receptionist, LocalDateTime.now(), "Batal");
        Booking checkedOut = Booking.restore("SO-OUT", customer, deluxeRoom,
                new DateRange(BASE.plusDays(2), BASE.plusDays(4)), 2, BookingStatus.CHECKED_OUT,
                new RegularPricing(), receptionist, LocalDateTime.now(), null);
        bookingRepository.save(cancelled);
        bookingRepository.save(checkedOut);

        assertTrue(checker.isRoomAvailable(deluxeRoom, new DateRange(BASE, BASE.plusDays(4)), null));
    }

    @Test
    void maintenanceRoomIsExcludedFromAvailability() {
        assertFalse(checker.isRoomAvailable(suiteMaintenance, new DateRange(BASE, BASE.plusDays(2)), null));

        List<Room> available = checker.findAvailableRooms(new DateRange(BASE, BASE.plusDays(2)), 2, null);
        assertEquals(1, available.size());
        assertEquals("201", available.get(0).getRoomNumber());
    }

    @Test
    void excludeBookingCodeAllowsReschedulingSameBooking() {
        assertTrue(checker.isRoomAvailable(stdRoom, new DateRange(BASE, BASE.plusDays(2)), "SO-101"));
    }

    @Test
    void filtersByGuestCapacityAndRoomTypeAndRejectsInvalidInputs() {
        List<Room> forThree = checker.findAvailableRooms(new DateRange(BASE.plusDays(5), BASE.plusDays(7)), 3, null);
        assertEquals(1, forThree.size());
        assertEquals("201", forThree.get(0).getRoomNumber());

        List<Room> onlyStd = checker.findAvailableRooms(new DateRange(BASE.plusDays(5), BASE.plusDays(7)), 2, "Standard");
        assertEquals(1, onlyStd.size());
        assertEquals("101", onlyStd.get(0).getRoomNumber());

        assertThrows(BusinessValidationException.class, () -> checker.findAvailableRooms(null, 1, null));
        assertThrows(BusinessValidationException.class, () -> checker.findAvailableRooms(new DateRange(BASE, BASE.plusDays(1)), 0, null));
        assertFalse(checker.isRoomAvailable(null, new DateRange(BASE, BASE.plusDays(1)), null));
    }
}
