package com.sakuraonsen.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Dokumen tagihan resmi untuk satu reservasi dengan total konsisten terhadap Booking.
 */
public class Invoice {

    private final String invoiceNumber;
    private final Booking booking;
    private final BigDecimal total;
    private final LocalDateTime issuedAt;

    public Invoice(String invoiceNumber, Booking booking, LocalDateTime issuedAt) {
        if (invoiceNumber == null || invoiceNumber.isBlank()) {
            throw new IllegalArgumentException("Nomor invoice wajib diisi.");
        }
        if (booking == null) {
            throw new IllegalArgumentException("Booking wajib ditentukan untuk invoice.");
        }
        if (issuedAt == null) {
            throw new IllegalArgumentException("Tanggal terbit invoice wajib diisi.");
        }
        this.invoiceNumber = invoiceNumber.trim();
        this.booking = booking;
        this.total = booking.calculateTotal().setScale(0, RoundingMode.HALF_UP);
        this.issuedAt = issuedAt;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public Booking getBooking() {
        return booking;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }
}
