package com.sakuraonsen.service;

import com.sakuraonsen.model.DateRange;
import com.sakuraonsen.model.Room;
import com.sakuraonsen.pricing.NightlyPrice;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.util.List;

@Component
public class RoomPricingCalculator {

    private final PricingConfiguration configuration;

    public RoomPricingCalculator(PricingConfiguration configuration) {
        this.configuration = configuration;
    }

    public List<NightlyPrice> calculateBreakdown(Room room, DateRange dateRange, BigDecimal discountPercent) {
        if (room == null) {
            throw new IllegalArgumentException("Kamar wajib ditentukan untuk menghitung harga.");
        }
        if (dateRange == null) {
            throw new IllegalArgumentException("Rentang tanggal wajib ditentukan untuk menghitung harga.");
        }
        BigDecimal discount = discountPercent == null ? BigDecimal.ZERO : discountPercent;
        if (discount.compareTo(BigDecimal.ZERO) < 0 || discount.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Diskon harus antara 0% sampai 100%.");
        }

        BigDecimal base = room.getBasePrice();
        BigDecimal discountFactor = BigDecimal.ONE.subtract(
                discount.divide(BigDecimal.valueOf(100)));
        BigDecimal weekendFactor = BigDecimal.ONE.add(configuration.getWeekendIncreasePercent()
                .divide(BigDecimal.valueOf(100)));

        return dateRange.eachNight().stream()
                .map(date -> {
                    boolean weekend = date.getDayOfWeek() == DayOfWeek.SATURDAY
                            || date.getDayOfWeek() == DayOfWeek.SUNDAY;
                    BigDecimal multiplier = (weekend ? weekendFactor : BigDecimal.ONE).multiply(discountFactor);
                    BigDecimal finalPrice = base.multiply(multiplier).setScale(0, RoundingMode.HALF_UP);
                    String note = weekend ? "Akhir pekan" : "Hari biasa";
                    if (discount.compareTo(BigDecimal.ZERO) > 0) {
                        note += " · diskon " + discount.stripTrailingZeros().toPlainString() + "%";
                    }
                    return new NightlyPrice(date, base, finalPrice, note);
                })
                .toList();
    }

    public BigDecimal calculateTotal(Room room, DateRange dateRange, BigDecimal discountPercent) {
        return calculateBreakdown(room, dateRange, discountPercent).stream()
                .map(NightlyPrice::finalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
