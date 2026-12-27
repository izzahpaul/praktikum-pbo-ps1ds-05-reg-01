package com.sakuraonsen.report;

import com.sakuraonsen.model.Booking;
import com.sakuraonsen.model.BookingStatus;
import com.sakuraonsen.model.Customer;
import com.sakuraonsen.model.DateRange;
import com.sakuraonsen.model.Payment;
import com.sakuraonsen.model.Receptionist;
import com.sakuraonsen.model.Room;
import com.sakuraonsen.model.RoomStatus;
import com.sakuraonsen.model.StandardRoom;
import com.sakuraonsen.payment.CashPayment;
import com.sakuraonsen.pricing.RegularPricing;
import com.sakuraonsen.repository.BookingRepository;
import com.sakuraonsen.repository.PaymentRepository;
import com.sakuraonsen.repository.RoomRepository;
import com.sakuraonsen.service.BusinessValidationException;
import com.sakuraonsen.service.ReportService;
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

class ReportServiceAndCsvTest {

    private static final LocalDate REF_DATE = LocalDate.of(2026, 12, 11);
    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-12-11T08:00:00Z"), ZoneId.of("Asia/Jakarta"));

    private ReportService reportService;

    @BeforeEach
    void setUp() {
        RoomRepository roomRepository = new RoomRepository();
        BookingRepository bookingRepository = new BookingRepository();
        PaymentRepository paymentRepository = new PaymentRepository();

        reportService = new ReportService(
                bookingRepository,
                roomRepository,
                paymentRepository,
                List.of(new CsvReportGenerator(), new ConsoleReportGenerator()),
                FIXED_CLOCK
        );

        Room r101 = roomRepository.save(new StandardRoom(null, "101", new BigDecimal("650000"), 2, RoomStatus.OCCUPIED));
        Room r102 = roomRepository.save(new StandardRoom(null, "102", new BigDecimal("650000"), 2, RoomStatus.AVAILABLE));
        roomRepository.save(new StandardRoom(null, "104", new BigDecimal("650000"), 2, RoomStatus.MAINTENANCE)); // Tidak dihitung bookable

        Customer customer = new Customer(1L, "Ananda", "3302110405950001", "081234567801", "", "");
        Receptionist rina = new Receptionist(1L, "rina", "hash", "Rina Takahashi");

        // Booking 2 malam (11..13 Des) -> 650.000 per malam
        Booking active = bookingRepository.save(Booking.restore("SO-REP-1", customer, r101,
                new DateRange(REF_DATE, REF_DATE.plusDays(2)), 2, BookingStatus.CHECKED_IN,
                new RegularPricing(), rina, LocalDateTime.now(FIXED_CLOCK), null));

        // Booking dibatalkan tidak boleh masuk laporan
        bookingRepository.save(Booking.restore("SO-REP-2", customer, r102,
                new DateRange(REF_DATE, REF_DATE.plusDays(1)), 1, BookingStatus.CANCELLED,
                new RegularPricing(), rina, LocalDateTime.now(FIXED_CLOCK), "Batal"));

        paymentRepository.save(new Payment(null, active, new BigDecimal("650000"), new BigDecimal("650000"),
                BigDecimal.ZERO, new CashPayment(), "CASH-1", LocalDateTime.now(FIXED_CLOCK), rina));
    }

    @Test
    void dailyAndMonthlySummaryExcludeCancelledAndMaintenanceRooms() {
        ReportSummary daily = reportService.generateSummary("DAILY", REF_DATE);
        // Bookable rooms = 2 (101 & 102; 104 maintenance dikecualikan); terisi = 1 => 50%
        assertEquals(2, daily.bookableRooms());
        assertEquals(50.0, daily.averageOccupancyRate());
        assertEquals(new BigDecimal("650000"), daily.totalRevenue());
        assertEquals(new BigDecimal("650000"), daily.totalCollectedPayments());

        ReportSummary monthly = reportService.generateSummary("MONTHLY", REF_DATE);
        assertEquals(31, monthly.dailyMetrics().size());
        assertEquals(new BigDecimal("1300000"), monthly.totalRevenue());
    }

    @Test
    void csvAndConsoleGeneratorsProduceValidFormattedOutput() {
        String csv = reportService.exportReport("CSV", "DAILY", REF_DATE);
        assertTrue(csv.startsWith("Tanggal,Kamar Terisi,Kamar Tersedia Jual,Okupansi (%),Pendapatan (Rp)"));
        assertTrue(csv.contains("2026-12-11,1,2,50.00,650000"));
        assertTrue(csv.contains("TOTAL,-,-,50.00,650000"));

        String console = reportService.exportReport("CONSOLE", "DAILY", REF_DATE);
        assertTrue(console.contains("Laporan DAILY"));
        assertTrue(console.contains("650000"));

        assertThrows(BusinessValidationException.class, () -> reportService.generateSummary("WEEKLY", REF_DATE));
        assertThrows(BusinessValidationException.class, () -> reportService.exportReport("PDF", "DAILY", REF_DATE));
    }
}
