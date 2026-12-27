package com.sakuraonsen.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

@Component
public class PricingConfiguration {

    private BigDecimal standardBasePrice;
    private BigDecimal deluxeBasePrice;
    private BigDecimal suiteBasePrice;
    private BigDecimal weekendIncreasePercent;

    public PricingConfiguration(
            @Value("${sakura.pricing.base-standard:1500000}") BigDecimal standardBasePrice,
            @Value("${sakura.pricing.base-deluxe:2500000}") BigDecimal deluxeBasePrice,
            @Value("${sakura.pricing.base-suite:5000000}") BigDecimal suiteBasePrice,
            @Value("${sakura.pricing.weekend-increase-percent:20}") BigDecimal weekendIncreasePercent) {
        update(standardBasePrice, deluxeBasePrice, suiteBasePrice, weekendIncreasePercent);
    }

    public synchronized void update(BigDecimal standardBasePrice, BigDecimal deluxeBasePrice,
                                    BigDecimal suiteBasePrice, BigDecimal weekendIncreasePercent) {
        validateBasePrice(standardBasePrice, "Standard");
        validateBasePrice(deluxeBasePrice, "Deluxe");
        validateBasePrice(suiteBasePrice, "Suite");
        if (weekendIncreasePercent == null || weekendIncreasePercent.compareTo(BigDecimal.ZERO) < 0
                || weekendIncreasePercent.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Kenaikan akhir pekan harus antara 0% sampai 100%.");
        }
        this.standardBasePrice = standardBasePrice.setScale(0, RoundingMode.HALF_UP);
        this.deluxeBasePrice = deluxeBasePrice.setScale(0, RoundingMode.HALF_UP);
        this.suiteBasePrice = suiteBasePrice.setScale(0, RoundingMode.HALF_UP);
        this.weekendIncreasePercent = weekendIncreasePercent;
    }

    public synchronized BigDecimal getBasePrice(String roomType) {
        if (roomType == null) {
            throw new IllegalArgumentException("Tipe kamar wajib ditentukan.");
        }
        return switch (roomType.trim().toLowerCase(Locale.ROOT)) {
            case "standard" -> standardBasePrice;
            case "deluxe" -> deluxeBasePrice;
            case "suite" -> suiteBasePrice;
            default -> throw new IllegalArgumentException("Tipe kamar tidak dikenal: " + roomType);
        };
    }

    public synchronized BigDecimal getStandardBasePrice() {
        return standardBasePrice;
    }

    public synchronized BigDecimal getDeluxeBasePrice() {
        return deluxeBasePrice;
    }

    public synchronized BigDecimal getSuiteBasePrice() {
        return suiteBasePrice;
    }

    public synchronized BigDecimal getWeekendIncreasePercent() {
        return weekendIncreasePercent;
    }

    private static void validateBasePrice(BigDecimal price, String roomType) {
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Harga dasar " + roomType + " harus lebih dari nol.");
        }
    }
}
