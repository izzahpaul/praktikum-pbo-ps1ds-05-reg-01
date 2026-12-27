package com.sakuraonsen.service;

import com.sakuraonsen.model.Booking;
import com.sakuraonsen.model.BookingStatus;
import com.sakuraonsen.model.Customer;
import com.sakuraonsen.model.DeluxeRoom;
import com.sakuraonsen.model.Receptionist;
import com.sakuraonsen.model.Room;
import com.sakuraonsen.model.RoomStatus;
import com.sakuraonsen.model.StandardRoom;
import com.sakuraonsen.payment.CashPayment;
import com.sakuraonsen.pricing.DiscountPricing;
import com.sakuraonsen.pricing.RegularPricing;
import com.sakuraonsen.pricing.WeekendPricing;
import com.sakuraonsen.repository.BookingRepository;
import com.sakuraonsen.repository.CustomerRepository;
import com.sakuraonsen.repository.InvoiceRepository;
import com.sakuraonsen.repository.PaymentRepository;
import com.sakuraonsen.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReservationServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 11);
    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-12-11T07:00:00Z"), ZoneId.of("Asia/Jakarta"));

    private RoomRepository roomRepository;
    private CustomerRepository customerRepository;
    private BookingRepository bookingRepository;
    private ReservationService reservationService;
    private BillingService billingService;

    private Room room101;
    private Room room201;
    private Room roomMaintenance;
    private Customer customer;
    private Receptionist receptionist;

    @BeforeEach
    void setUp() {
        roomRepository = new RoomRepository();
        customerRepository = new CustomerRepository();
        bookingRepository = new BookingRepository();
        PaymentRepository paymentRepository = new PaymentRepository();
        InvoiceRepository invoiceRepository = new InvoiceRepository();

        AvailabilityChecker availabilityChecker = new AvailabilityChecker(roomRepository, bookingRepository);
        reservationService = new ReservationService(
                bookingRepository,
                roomRepository,
                customerRepository,
                availabilityChecker,
                new RoomPricingCalculator(new PricingConfiguration(
                        new BigDecimal("1500000"), new BigDecimal("2500000"),
                        new BigDecimal("5000000"), new BigDecimal("20"))),
                List.of(new RegularPricing(), new WeekendPricing(), new DiscountPricing()),
                FIXED_CLOCK
        );
        billingService = new BillingService(
                bookingRepository,
                paymentRepository,
                invoiceRepository,
                List.of(new CashPayment()),
                FIXED_CLOCK
        );

        room101 = roomRepository.save(new StandardRoom(null, "101", new BigDecimal("650000"), 2, RoomStatus.AVAILABLE));
        room201 = roomRepository.save(new DeluxeRoom(null, "201", new BigDecimal("1050000"), 3, RoomStatus.AVAILABLE));
        roomMaintenance = roomRepository.save(new StandardRoom(null, "104", new BigDecimal("650000"), 2, RoomStatus.MAINTENANCE));
        customer = customerRepository.save(new Customer(null, "Ananda", "3302110405950001", "081234567801", "", ""));
        receptionist = new Receptionist(1L, "rina", "hash", "Rina Takahashi");
    }

    @Test
    void createBookingRejectsPastDateInvalidRangeMaintenanceAndOverlap() {
        assertThrows(BusinessValidationException.class, () -> reservationService.createBooking(
                customer.getCustomerId(), room101.getRoomId(), TODAY.minusDays(1), TODAY.plusDays(1), 1, "REGULAR", receptionist));

        assertThrows(BusinessValidationException.class, () -> reservationService.createBooking(
                customer.getCustomerId(), room101.getRoomId(), TODAY, TODAY, 1, "REGULAR", receptionist));

        assertThrows(ConflictException.class, () -> reservationService.createBooking(
                customer.getCustomerId(), roomMaintenance.getRoomId(), TODAY, TODAY.plusDays(1), 1, "REGULAR", receptionist));

        Booking created = reservationService.createBooking(
                customer.getCustomerId(), room101.getRoomId(), TODAY, TODAY.plusDays(2), 2, "REGULAR", receptionist);
        assertNotNull(created.getBookingCode());

        // Overlap ditolak dengan 409 ConflictException
        assertThrows(ConflictException.class, () -> reservationService.createBooking(
                customer.getCustomerId(), room101.getRoomId(), TODAY.plusDays(1), TODAY.plusDays(3), 1, "REGULAR", receptionist));

        // Back-to-back diterima
        Booking backToBack = reservationService.createBooking(
                customer.getCustomerId(), room101.getRoomId(), TODAY.plusDays(2), TODAY.plusDays(4), 1, "REGULAR", receptionist);
        assertEquals(BookingStatus.CONFIRMED, backToBack.getStatus());
    }

    @Test
    void walkInCheckInAndCheckOutRequiresPaymentOrExplicitConfirmation() {
        Booking booking = reservationService.createBooking(
                customer.getCustomerId(), room101.getRoomId(), TODAY, TODAY.plusDays(2), 2, "REGULAR", receptionist);

        Booking checkedIn = reservationService.checkIn(booking.getBookingCode());
        assertEquals(BookingStatus.CHECKED_IN, checkedIn.getStatus());
        assertEquals(RoomStatus.OCCUPIED, room101.getStatus());

        // Check-out dengan sisa tagihan tanpa konfirmasi ditolak
        assertThrows(BusinessValidationException.class,
                () -> reservationService.checkOut(booking.getBookingCode(), false));

        // Lunasi pembayaran lalu check-out
        billingService.recordPayment(booking.getBookingCode(), booking.calculateTotal(), booking.calculateTotal(), "CASH", receptionist);
        Booking checkedOut = reservationService.checkOut(booking.getBookingCode(), false);
        assertEquals(BookingStatus.CHECKED_OUT, checkedOut.getStatus());
        assertEquals(RoomStatus.CLEANING, room101.getStatus());
    }

    @Test
    void checkOutWithRemainingBalanceSucceedsWhenExplicitlyConfirmed() {
        Booking booking = reservationService.createBooking(
                customer.getCustomerId(), room101.getRoomId(), TODAY, TODAY.plusDays(1), 1, "REGULAR", receptionist);
        reservationService.checkIn(booking.getBookingCode());

        Booking checkedOut = reservationService.checkOut(booking.getBookingCode(), true);
        assertEquals(BookingStatus.CHECKED_OUT, checkedOut.getStatus());
        assertEquals(RoomStatus.CLEANING, room101.getStatus());
    }

    @Test
    void rescheduleUpdatesRoomDatesStrategyAndRecalculatesTotal() {
        Booking booking = reservationService.createBooking(
                customer.getCustomerId(), room101.getRoomId(), TODAY.plusDays(1), TODAY.plusDays(3), 2, "REGULAR", receptionist);
        assertEquals(new BigDecimal("1560000"), booking.calculateTotal());

        Booking updated = reservationService.updateBooking(
                booking.getBookingCode(), room201.getRoomId(), TODAY.plusDays(1), TODAY.plusDays(4),
                3, "REGULAR", new BigDecimal("10"));

        assertEquals(room201, updated.getRoom());
        assertEquals(3, updated.getGuests());
        // Sabtu + Minggu naik 20%, lalu diskon 10% diterapkan per malam.
        assertEquals(new BigDecimal("3213000"), updated.calculateTotal());
        assertEquals(new BigDecimal("10"), updated.getDiscountPercent());
    }

    @Test
    void bookingPersistsDiscountAndKeepsItsQuotedPriceWhenRoomRateChanges() {
        Booking booking = reservationService.createBooking(
                customer.getCustomerId(), room101.getRoomId(), TODAY, TODAY.plusDays(2),
                2, "REGULAR", new BigDecimal("10"), receptionist);
        BigDecimal quotedTotal = booking.calculateTotal();

        assertEquals(new BigDecimal("1287000"), quotedTotal);
        assertEquals(new BigDecimal("10"), booking.getDiscountPercent());

        room101.setBasePrice(new BigDecimal("2000000"));

        assertEquals(quotedTotal, booking.calculateTotal());
        assertEquals(quotedTotal, booking.getRemainingBalance());
    }

    @Test
    void quoteAndBookingRejectDiscountOutsideZeroToOneHundredPercent() {
        assertThrows(BusinessValidationException.class, () -> reservationService.quotePrice(
                room101.getRoomId(), TODAY, TODAY.plusDays(1), "REGULAR", new BigDecimal("100.01")));
        assertThrows(BusinessValidationException.class, () -> reservationService.createBooking(
                customer.getCustomerId(), room101.getRoomId(), TODAY, TODAY.plusDays(1),
                1, "REGULAR", new BigDecimal("-1"), receptionist));
    }

    @Test
    void cancelAndQuoteAndDashboardSummaryWorkCorrectly() {
        QuoteResult quote = reservationService.quotePrice(room201.getRoomId(), TODAY, TODAY.plusDays(2), "WEEKEND");
        assertEquals(2, quote.breakdown().size());

        Booking arrival = reservationService.createBooking(
                customer.getCustomerId(), room101.getRoomId(), TODAY, TODAY.plusDays(1), 1, "REGULAR", receptionist);
        Booking toCancel = reservationService.createBooking(
                customer.getCustomerId(), room201.getRoomId(), TODAY.plusDays(2), TODAY.plusDays(4), 2, "REGULAR", receptionist);

        assertThrows(BusinessValidationException.class,
                () -> reservationService.cancelBooking(toCancel.getBookingCode(), ""));
        Booking cancelled = reservationService.cancelBooking(toCancel.getBookingCode(), "Permintaan tamu");
        assertEquals(BookingStatus.CANCELLED, cancelled.getStatus());

        DashboardSummary summary = reservationService.getDashboardToday();
        assertEquals(1, summary.arrivalsCount());
        assertEquals(0, summary.departuresCount());
        assertEquals(2, summary.availableRoomsCount());
        assertEquals(2, summary.bookableRoomsCount());
        assertEquals(arrival.getBookingCode(), summary.arrivalsToday().get(0).getBookingCode());
    }
}
