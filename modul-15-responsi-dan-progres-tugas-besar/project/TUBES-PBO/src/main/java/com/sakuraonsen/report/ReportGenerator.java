package com.sakuraonsen.report;

/**
 * Kontrak generator laporan ke berbagai format keluaran (CSV, konsol, dll.).
 */
public interface ReportGenerator {

    String getFormat();

    String generate(ReportSummary summary);
}
