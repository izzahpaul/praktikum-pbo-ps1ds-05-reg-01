package com.sakuraonsen.service;

import com.sakuraonsen.model.DateRange;
import com.sakuraonsen.model.Room;
import com.sakuraonsen.pricing.NightlyPrice;
import com.sakuraonsen.pricing.PricingStrategy;

import java.math.BigDecimal;
import java.util.List;

/**
 * Hasil kalkulasi estimasi tarif sebelum konfirmasi reservasi.
 */
public record QuoteResult(
        Room room,
        DateRange dateRange,
        PricingStrategy strategy,
        List<NightlyPrice> breakdown,
        BigDecimal total,
        BigDecimal discountPercent
) {
}
