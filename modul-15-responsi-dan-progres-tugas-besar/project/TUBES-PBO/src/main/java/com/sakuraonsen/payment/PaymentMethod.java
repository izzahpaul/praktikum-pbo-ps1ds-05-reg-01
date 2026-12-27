package com.sakuraonsen.payment;

import java.math.BigDecimal;

/**
 * Kontrak metode pembayaran agar pencatatan dan kalkulasi kembalian berjalan polimorfik.
 */
public interface PaymentMethod {

    String getCode();

    String getDisplayName();

    boolean supportsChange();

    PaymentReceipt processPayment(BigDecimal amountToApply, BigDecimal tenderedAmount);
}
