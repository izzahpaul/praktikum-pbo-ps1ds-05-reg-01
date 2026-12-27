package com.sakuraonsen.pricing;

import com.sakuraonsen.model.DateRange;
import com.sakuraonsen.model.Room;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Strategi harga diskon untuk durasi menginap panjang (bawaan minimal 3 malam, diskon 10%).
 */
@Component
public class DiscountPricing implements PricingStrategy {

    private final BigDecimal discountRate;
    private final int minNights;

    public DiscountPricing() {
        this(new BigDecimal("0.10"), 3);
    }

    @Autowired
    public DiscountPricing(
            @Value("${sakura.pricing.long-stay-discount-rate:0.10}") BigDecimal discountRate,
            @Value("${sakura.pricing.long-stay-min-nights:3}") int minNights) {
        if (discountRate == null || discountRate.compareTo(BigDecimal.ZERO) < 0
                || discountRate.compareTo(BigDecimal.ONE) >= 0) {
            throw new IllegalArgumentException("Persentase diskon harus antara 0 dan < 1.");
        }
        if (minNights < 1) {
            throw new IllegalArgumentException("Minimal malam diskon adalah 1.");
        }
        this.discountRate = discountRate;
        this.minNights = minNights;
    }

    @Override
    public String getCode() {
        return "DISCOUNT";
    }

    @Override
    public String getDisplayName() {
        int pct = discountRate.multiply(BigDecimal.valueOf(100)).intValue();
        return "Diskon Menginap (" + pct + "%)";
    }

    @Override
    public String getDescription() {
        int pct = discountRate.multiply(BigDecimal.valueOf(100)).intValue();
        return "Diskon " + pct + "% untuk menginap minimal " + minNights + " malam";
    }

    @Override
    public BigDecimal calculatePrice(Room room, DateRange dateRange) {
        return calculateBreakdown(room, dateRange).stream()
                .map(NightlyPrice::finalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public List<NightlyPrice> calculateBreakdown(Room room, DateRange dateRange) {
        RegularPricing.validateInputs(room, dateRange);
        BigDecimal base = room.getBasePrice().setScale(0, RoundingMode.HALF_UP);
        boolean eligible = dateRange.nights() >= minNights;
        BigDecimal factor = BigDecimal.ONE.subtract(discountRate);
        BigDecimal discountedNight = eligible
                ? base.multiply(factor).setScale(0, RoundingMode.HALF_UP)
                : base;
        String note = eligible
                ? "Diskon menginap >=" + minNights + " malam"
                : "Tarif reguler (<" + minNights + " malam)";
        return dateRange.eachNight().stream()
                .map(date -> new NightlyPrice(date, base, discountedNight, note))
                .toList();
    }
}
