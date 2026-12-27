package com.sakuraonsen.pricing;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Rincian harga untuk satu malam menginap.
 */
public record NightlyPrice(
        LocalDate date,
        BigDecimal basePrice,
        BigDecimal finalPrice,
        String note
) {
}
