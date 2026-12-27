package com.sakuraonsen.pricing;

import com.sakuraonsen.model.DateRange;
import com.sakuraonsen.model.Room;

import java.math.BigDecimal;
import java.util.List;

/**
 * Kontrak strategi perhitungan tarif menginap untuk mendukung polimorfisme harga.
 */
public interface PricingStrategy {

    String getCode();

    String getDisplayName();

    String getDescription();

    BigDecimal calculatePrice(Room room, DateRange dateRange);

    List<NightlyPrice> calculateBreakdown(Room room, DateRange dateRange);
}
