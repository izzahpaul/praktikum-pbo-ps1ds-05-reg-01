package com.sakuraonsen.model;

import com.sakuraonsen.payment.PaymentMethod;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Catatan pembayaran (DP atau pelunasan) untuk satu reservasi.
 */
public class Payment {

    private Long paymentId;
    private final Booking booking;
    private final BigDecimal amount;
    private final BigDecimal tenderedAmount;
    private final BigDecimal changeAmount;
    private final PaymentMethod method;
    private final String referenceCode;
    private final LocalDateTime paidAt;
    private final Receptionist receivedBy;

    public Payment(Long paymentId, Booking booking, BigDecimal amount,
                   BigDecimal tenderedAmount, BigDecimal changeAmount,
                   PaymentMethod method, String referenceCode,
                   LocalDateTime paidAt, Receptionist receivedBy) {
        if (booking == null) {
            throw new IllegalArgumentException("Booking wajib ditentukan.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Nominal pembayaran harus lebih dari nol.");
        }
        if (method == null) {
            throw new IllegalArgumentException("Metode pembayaran wajib ditentukan.");
        }
        if (paidAt == null) {
            throw new IllegalArgumentException("Waktu pembayaran wajib tercatat.");
        }
        if (receivedBy == null) {
            throw new IllegalArgumentException("Petugas penerima pembayaran wajib tercatat.");
        }
        this.paymentId = paymentId;
        this.booking = booking;
        this.amount = amount.setScale(0, RoundingMode.HALF_UP);
        this.tenderedAmount = (tenderedAmount != null ? tenderedAmount : amount).setScale(0, RoundingMode.HALF_UP);
        this.changeAmount = (changeAmount != null ? changeAmount : BigDecimal.ZERO).setScale(0, RoundingMode.HALF_UP);
        this.method = method;
        this.referenceCode = (referenceCode == null) ? "" : referenceCode.trim();
        this.paidAt = paidAt;
        this.receivedBy = receivedBy;
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(Long paymentId) {
        this.paymentId = paymentId;
    }

    public Booking getBooking() {
        return booking;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getTenderedAmount() {
        return tenderedAmount;
    }

    public BigDecimal getChangeAmount() {
        return changeAmount;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public String getReferenceCode() {
        return referenceCode;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public Receptionist getReceivedBy() {
        return receivedBy;
    }
}
