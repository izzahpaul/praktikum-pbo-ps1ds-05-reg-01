package com.sakuraonsen.pricing;

import com.sakuraonsen.model.DateRange;
import com.sakuraonsen.model.Room;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Strategi harga standar menggunakan tarif dasar kamar per malam.
 */
@Component
public class RegularPricing implements PricingStrategy {

    @Override
    public String getCode() {
        return "REGULAR";
    }

    @Override
    public String getDisplayName() {
        return "Reguler";
    }

    @Override
    public String getDescription() {
        return "Tarif dasar kamar per malam";
    }

    @Override
    public BigDecimal calculatePrice(Room room, DateRange dateRange) {
        return calculateBreakdown(room, dateRange).stream()
                .map(NightlyPrice::finalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public List<NightlyPrice> calculateBreakdown(Room room, DateRange dateRange) {
        validateInputs(room, dateRange);
        BigDecimal base = room.getBasePrice().setScale(0, RoundingMode.HALF_UP);
        return dateRange.eachNight().stream()
                .map(date -> new NightlyPrice(date, base, base, "Tarif reguler"))
                .toList();
    }

    protected static void validateInputs(Room room, DateRange dateRange) {
        if (room == null) {
            throw new IllegalArgumentException("Kamar wajib ditentukan untuk menghitung harga.");
        }
        if (dateRange == null) {
            throw new IllegalArgumentException("Rentang tanggal wajib ditentukan untuk menghitung harga.");
        }
    }
}
