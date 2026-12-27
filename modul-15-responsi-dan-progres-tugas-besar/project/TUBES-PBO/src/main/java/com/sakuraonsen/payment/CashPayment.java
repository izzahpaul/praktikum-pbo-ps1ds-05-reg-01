package com.sakuraonsen.payment;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Pembayaran tunai (Cash) yang menghitung uang diterima dan kembalian tamu.
 */
@Component
public class CashPayment implements PaymentMethod {

    private final AtomicLong sequence = new AtomicLong(100);

    @Override
    public String getCode() {
        return "CASH";
    }

    @Override
    public String getDisplayName() {
        return "Tunai (Cash)";
    }

    @Override
    public boolean supportsChange() {
        return true;
    }

    @Override
    public PaymentReceipt processPayment(BigDecimal amountToApply, BigDecimal tenderedAmount) {
        if (amountToApply == null || amountToApply.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Jumlah pembayaran harus lebih dari nol.");
        }
        BigDecimal applied = amountToApply.setScale(0, RoundingMode.HALF_UP);
        BigDecimal tendered = (tenderedAmount == null)
                ? applied
                : tenderedAmount.setScale(0, RoundingMode.HALF_UP);
        if (tendered.compareTo(applied) < 0) {
            throw new IllegalArgumentException("Uang tunai yang diterima kurang dari nominal tagihan yang dibayar.");
        }
        BigDecimal change = tendered.subtract(applied);
        String ref = "CASH-" + sequence.incrementAndGet();
        return new PaymentReceipt(applied, tendered, change, ref);
    }
}
