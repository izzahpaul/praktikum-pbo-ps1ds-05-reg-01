package com.sakuraonsen.service;

import com.sakuraonsen.model.Booking;
import com.sakuraonsen.model.BookingStatus;
import com.sakuraonsen.model.DateRange;
import com.sakuraonsen.model.Payment;
import com.sakuraonsen.model.Room;
import com.sakuraonsen.pricing.NightlyPrice;
import com.sakuraonsen.report.ReportGenerator;
import com.sakuraonsen.report.ReportSummary;
import com.sakuraonsen.repository.BookingRepository;
import com.sakuraonsen.repository.PaymentRepository;
import com.sakuraonsen.repository.RoomRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Layanan pembuatan ringkasan dan ekspor laporan okupansi serta pendapatan harian/bulanan.
 */
@Service
public class ReportService {

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final PaymentRepository paymentRepository;
    private final Map<String, ReportGenerator> generators;
    private final Clock clock;

    public ReportService(BookingRepository bookingRepository,
                         RoomRepository roomRepository,
                         PaymentRepository paymentRepository,
                         List<ReportGenerator> reportGenerators,
                         Clock clock) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.paymentRepository = paymentRepository;
        this.generators = reportGenerators.stream()
                .collect(Collectors.toMap(g -> g.getFormat().toUpperCase(), Function.identity()));
        this.clock = clock;
    }

    public ReportSummary generateSummary(String period, LocalDate referenceDate) {
        LocalDate ref = (referenceDate != null) ? referenceDate : LocalDate.now(clock);
        String normalizedPeriod = (period == null || period.isBlank()) ? "DAILY" : period.trim().toUpperCase();

        LocalDate startDate;
        LocalDate endDate;
        if ("DAILY".equals(normalizedPeriod)) {
            startDate = ref;
            endDate = ref;
        } else if ("MONTHLY".equals(normalizedPeriod)) {
            startDate = ref.withDayOfMonth(1);
            endDate = ref.withDayOfMonth(ref.lengthOfMonth());
        } else {
            throw new BusinessValidationException("Periode laporan harus DAILY atau MONTHLY.");
        }

        List<Room> allRooms = roomRepository.findAllSorted();
        int totalRooms = allRooms.size();
        int bookableRooms = (int) allRooms.stream().filter(Room::isBookable).count();

        List<Booking> activeBookings = bookingRepository.findAll().stream()
                .filter(b -> b.getStatus() != BookingStatus.CANCELLED)
                .toList();

        List<ReportSummary.DailyMetric> dailyMetrics = new ArrayList<>();
        BigDecimal totalRevenue = BigDecimal.ZERO;
        double occupancySum = 0.0;

        LocalDate cursor = startDate;
        while (!cursor.isAfter(endDate)) {
            final LocalDate day = cursor;
            List<Booking> stayingThatNight = activeBookings.stream()
                    .filter(b -> b.getDateRange().includesNight(day))
                    .toList();

            int occupiedRooms = (int) stayingThatNight.stream()
                    .map(b -> b.getRoom().getRoomId())
                    .distinct()
                    .count();

            BigDecimal dailyRevenue = stayingThatNight.stream()
                    .flatMap(b -> b.getNightlyBreakdown().stream())
                    .filter(np -> np.date().equals(day))
                    .map(NightlyPrice::finalPrice)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            double occRate = bookableRooms == 0
                    ? 0.0
                    : Math.round((occupiedRooms * 10000.0) / bookableRooms) / 100.0;

            dailyMetrics.add(new ReportSummary.DailyMetric(day, occupiedRooms, bookableRooms, occRate, dailyRevenue));
            totalRevenue = totalRevenue.add(dailyRevenue);
            occupancySum += occRate;
            cursor = cursor.plusDays(1);
        }

        double avgOccupancy = dailyMetrics.isEmpty()
                ? 0.0
                : Math.round((occupancySum / dailyMetrics.size()) * 100.0) / 100.0;

        DateRange periodRange = new DateRange(startDate, endDate.plusDays(1));
        int totalBookings = (int) activeBookings.stream()
                .filter(b -> b.getDateRange().overlaps(periodRange))
                .count();

        BigDecimal totalCollectedPayments = paymentRepository.findAll().stream()
                .filter(p -> p.getBooking().getStatus() != BookingStatus.CANCELLED)
                .filter(p -> {
                    LocalDate paidDate = p.getPaidAt().toLocalDate();
                    return !paidDate.isBefore(startDate) && !paidDate.isAfter(endDate);
                })
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new ReportSummary(
                normalizedPeriod,
                startDate,
                endDate,
                totalRooms,
                bookableRooms,
                avgOccupancy,
                totalRevenue,
                totalCollectedPayments,
                totalBookings,
                List.copyOf(dailyMetrics)
        );
    }

    public String exportReport(String format, String period, LocalDate referenceDate) {
        String key = (format == null || format.isBlank()) ? "CSV" : format.trim().toUpperCase();
        ReportGenerator generator = generators.get(key);
        if (generator == null) {
            throw new BusinessValidationException("Format laporan tidak dikenal: " + format);
        }
        ReportSummary summary = generateSummary(period, referenceDate);
        return generator.generate(summary);
    }
}
