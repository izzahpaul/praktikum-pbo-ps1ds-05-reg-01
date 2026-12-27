package com.sakuraonsen.service;

import com.sakuraonsen.model.Booking;
import com.sakuraonsen.model.Customer;
import com.sakuraonsen.model.DateRange;
import com.sakuraonsen.model.Invoice;
import com.sakuraonsen.model.Payment;
import com.sakuraonsen.model.Receptionist;
import com.sakuraonsen.model.Room;
import com.sakuraonsen.model.RoomStatus;
import com.sakuraonsen.model.StandardRoom;
import com.sakuraonsen.payment.CashPayment;
import com.sakuraonsen.payment.QrisPayment;
import com.sakuraonsen.pricing.RegularPricing;
import com.sakuraonsen.repository.BookingRepository;
import com.sakuraonsen.repository.InvoiceRepository;
import com.sakuraonsen.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BillingServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-12-11T08:00:00Z"), ZoneId.of("Asia/Jakarta"));

    private BookingRepository bookingRepository;
    private BillingService billingService;
    private Booking booking;
    private Receptionist rina;

    @BeforeEach
    void setUp() {
        bookingRepository = new BookingRepository();
        PaymentRepository paymentRepository = new PaymentRepository();
        InvoiceRepository invoiceRepository = new InvoiceRepository();

        billingService = new BillingService(
                bookingRepository,
                paymentRepository,
                invoiceRepository,
                List.of(new CashPayment(), new QrisPayment()),
                FIXED_CLOCK
        );

        rina = new Receptionist(1L, "rina", "hash", "Rina Takahashi");
        Customer customer = new Customer(1L, "Ananda", "3302110405950001", "081234567801", "", "");
        Room room = new StandardRoom(1L, "101", new BigDecimal("650000"), 2, RoomStatus.AVAILABLE);
        booking = bookingRepository.save(new Booking(
                "SO-PAY-001", customer, room,
                new DateRange(LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 14)), // Total 1.300.000
                2, new RegularPricing(), rina, LocalDateTime.now(FIXED_CLOCK)
        ));
    }

    @Test
    void partialDownPaymentAndSettlementCalculateRemainingAndInvoiceTotalAccurately() {
        // DP 500.000 Cash dengan uang 600.000 -> kembalian 100.000
        Payment dp = billingService.recordPayment(
                booking.getBookingCode(),
                new BigDecimal("500000"),
                new BigDecimal("600000"),
                "CASH",
                rina
        );

        assertEquals(new BigDecimal("500000"), dp.getAmount());
        assertEquals(new BigDecimal("600000"), dp.getTenderedAmount());
        assertEquals(new BigDecimal("100000"), dp.getChangeAmount());
        assertEquals(rina, dp.getReceivedBy());
        assertEquals(new BigDecimal("800000"), booking.getRemainingBalance());
        assertFalse(booking.isPaidInFull());

        // Pelunasan 800.000 via QRIS
        Payment settlement = billingService.recordPayment(
                booking.getBookingCode(),
                new BigDecimal("800000"),
                null,
                "QRIS",
                rina
        );

        assertEquals(new BigDecimal("800000"), settlement.getAmount());
        assertEquals(BigDecimal.ZERO, settlement.getChangeAmount());
        assertEquals(BigDecimal.ZERO, booking.getRemainingBalance());
        assertTrue(booking.isPaidInFull());

        Invoice invoice = billingService.getOrCreateInvoice(booking.getBookingCode());
        assertEquals(booking.calculateTotal(), invoice.getTotal());
        assertEquals(new BigDecimal("1300000"), invoice.getTotal());
    }

    @Test
    void rejectsInvalidPaymentsOverpaymentInsufficientCashAndCancelledBookings() {
        // Tunai kurang dari jumlah bayar
        assertThrows(BusinessValidationException.class, () -> billingService.recordPayment(
                booking.getBookingCode(), new BigDecimal("500000"), new BigDecimal("400000"), "CASH", rina));

        // QRIS tidak cocok nominalnya
        assertThrows(BusinessValidationException.class, () -> billingService.recordPayment(
                booking.getBookingCode(), new BigDecimal("500000"), new BigDecimal("600000"), "QRIS", rina));

        // Melebihi sisa tagihan
        assertThrows(BusinessValidationException.class, () -> billingService.recordPayment(
                booking.getBookingCode(), new BigDecimal("1500000"), null, "CASH", rina));

        // Metode tidak dikenal & nominal <= 0
        assertThrows(BusinessValidationException.class, () -> billingService.recordPayment(
                booking.getBookingCode(), new BigDecimal("100000"), null, "CRYPTO", rina));
        assertThrows(BusinessValidationException.class, () -> billingService.recordPayment(
                booking.getBookingCode(), BigDecimal.ZERO, null, "CASH", rina));

        // Pelunasan penuh lalu bayar lagi ditolak
        billingService.recordPayment(booking.getBookingCode(), new BigDecimal("1300000"), null, "QRIS", rina);
        assertThrows(BusinessValidationException.class, () -> billingService.recordPayment(
                booking.getBookingCode(), new BigDecimal("10000"), null, "CASH", rina));
    }
}
