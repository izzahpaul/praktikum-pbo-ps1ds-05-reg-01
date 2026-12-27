package com.sakuraonsen.payment;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Pembayaran non-tunai QRIS (simulasi) tanpa kembalian.
 */
@Component
public class QrisPayment implements PaymentMethod {

    private final AtomicLong sequence = new AtomicLong(1000);

    @Override
    public String getCode() {
        return "QRIS";
    }

    @Override
    public String getDisplayName() {
        return "QRIS (Simulasi)";
    }

    @Override
    public boolean supportsChange() {
        return false;
    }

    @Override
    public PaymentReceipt processPayment(BigDecimal amountToApply, BigDecimal tenderedAmount) {
        if (amountToApply == null || amountToApply.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Jumlah pembayaran harus lebih dari nol.");
        }
        BigDecimal applied = amountToApply.setScale(0, RoundingMode.HALF_UP);
        if (tenderedAmount != null && tenderedAmount.setScale(0, RoundingMode.HALF_UP).compareTo(applied) != 0) {
            throw new IllegalArgumentException("Nominal QRIS harus sama persis dengan jumlah yang dibayarkan.");
        }
        String ref = "QRIS-" + sequence.incrementAndGet();
        return new PaymentReceipt(applied, applied, BigDecimal.ZERO, ref);
    }
}
