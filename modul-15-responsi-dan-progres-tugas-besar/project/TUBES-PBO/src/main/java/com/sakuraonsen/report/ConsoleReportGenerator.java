package com.sakuraonsen.report;

import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Menghasilkan ringkasan laporan terformat untuk tampilan teks/konsol.
 */
@Component
public class ConsoleReportGenerator implements ReportGenerator {

    @Override
    public String getFormat() {
        return "CONSOLE";
    }

    @Override
    public String generate(ReportSummary summary) {
        if (summary == null) {
            throw new IllegalArgumentException("Ringkasan laporan tidak boleh kosong.");
        }
        StringBuilder sb = new StringBuilder();
        sb.append("=== Laporan ").append(summary.periodType())
                .append(" (").append(summary.startDate()).append(" s/d ").append(summary.endDate()).append(") ===\n");
        sb.append(String.format(Locale.US, "%-12s | %-8s | %-10s | %-15s%n",
                "Tanggal", "Terisi", "Okupansi", "Pendapatan (Rp)"));
        sb.append("------------------------------------------------------\n");
        for (ReportSummary.DailyMetric m : summary.dailyMetrics()) {
            sb.append(String.format(Locale.US, "%-12s | %2d / %-3d | %7.2f%%   | %15s%n",
                    m.date(), m.occupiedRooms(), m.bookableRooms(),
                    m.occupancyRate(), m.revenue().toPlainString()));
        }
        sb.append("------------------------------------------------------\n");
        sb.append(String.format(Locale.US, "Rata-rata Okupansi: %.2f%% | Total Pendapatan: Rp %s | Total Dibayar: Rp %s%n",
                summary.averageOccupancyRate(),
                summary.totalRevenue().toPlainString(),
                summary.totalCollectedPayments().toPlainString()));
        return sb.toString();
    }
}
