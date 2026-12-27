package com.sakuraonsen.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Generator kode booking dan nomor invoice unik.
 */
public final class CodeGenerator {

    private static final DateTimeFormatter COMPACT_DATE = DateTimeFormatter.BASIC_ISO_DATE;
    private static final AtomicInteger BOOKING_SEQ = new AtomicInteger(100);
    private static final AtomicInteger INVOICE_SEQ = new AtomicInteger(100);

    private CodeGenerator() {
    }

    public static String nextBookingCode(LocalDate date) {
        LocalDate target = (date != null) ? date : LocalDate.now();
        return "SO-" + target.format(COMPACT_DATE) + "-" + String.format("%04d", BOOKING_SEQ.incrementAndGet());
    }

    public static String nextInvoiceNumber(LocalDate date) {
        LocalDate target = (date != null) ? date : LocalDate.now();
        return "INV-" + target.format(COMPACT_DATE) + "-" + String.format("%04d", INVOICE_SEQ.incrementAndGet());
    }
}
