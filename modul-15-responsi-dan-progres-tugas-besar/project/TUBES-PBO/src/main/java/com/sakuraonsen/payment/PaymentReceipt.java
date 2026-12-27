package com.sakuraonsen.payment;

import java.math.BigDecimal;

/**
 * Hasil pemrosesan transaksi pembayaran oleh metode bayar tertentu.
 */
public record PaymentReceipt(
        BigDecimal appliedAmount,
        BigDecimal tenderedAmount,
        BigDecimal changeAmount,
        String referenceCode
) {
}
