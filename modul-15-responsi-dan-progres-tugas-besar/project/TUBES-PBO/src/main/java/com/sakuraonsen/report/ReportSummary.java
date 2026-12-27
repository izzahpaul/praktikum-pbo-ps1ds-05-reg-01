package com.sakuraonsen.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Ringkasan data laporan okupansi dan pendapatan harian atau bulanan.
 */
public record ReportSummary(
        String periodType,
        LocalDate startDate,
        LocalDate endDate,
        int totalRooms,
        int bookableRooms,
        double averageOccupancyRate,
        BigDecimal totalRevenue,
        BigDecimal totalCollectedPayments,
        int totalBookings,
        List<DailyMetric> dailyMetrics
) {

    /**
     * Metrik okupansi dan pendapatan untuk satu hari kalender.
     */
    public record DailyMetric(
            LocalDate date,
            int occupiedRooms,
            int bookableRooms,
            double occupancyRate,
            BigDecimal revenue
    ) {
    }
}
