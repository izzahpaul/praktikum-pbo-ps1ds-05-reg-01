package com.sakuraonsen.report;

import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Menghasilkan laporan okupansi dan pendapatan dalam format CSV standar.
 */
@Component
public class CsvReportGenerator implements ReportGenerator {

    @Override
    public String getFormat() {
        return "CSV";
    }

    @Override
    public String generate(ReportSummary summary) {
        if (summary == null) {
            throw new IllegalArgumentException("Ringkasan laporan tidak boleh kosong.");
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Tanggal,Kamar Terisi,Kamar Tersedia Jual,Okupansi (%),Pendapatan (Rp)\n");
        for (ReportSummary.DailyMetric metric : summary.dailyMetrics()) {
            sb.append(escapeCsv(metric.date().toString())).append(',')
                    .append(metric.occupiedRooms()).append(',')
                    .append(metric.bookableRooms()).append(',')
                    .append(String.format(Locale.US, "%.2f", metric.occupancyRate())).append(',')
                    .append(metric.revenue().toPlainString()).append('\n');
        }
        sb.append("TOTAL,-,-,").append(String.format(Locale.US, "%.2f", summary.averageOccupancyRate()))
                .append(',').append(summary.totalRevenue().toPlainString()).append('\n');
        return sb.toString();
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
