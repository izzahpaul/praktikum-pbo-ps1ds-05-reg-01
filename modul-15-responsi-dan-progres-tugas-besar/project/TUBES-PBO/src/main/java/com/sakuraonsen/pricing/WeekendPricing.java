package com.sakuraonsen.pricing;

import com.sakuraonsen.model.DateRange;
import com.sakuraonsen.model.Room;
import com.sakuraonsen.service.PricingConfiguration;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.util.List;

/**
 * Strategi harga akhir pekan dengan pengali khusus untuk malam Sabtu dan Minggu.
 */
@Component
public class WeekendPricing implements PricingStrategy {

    private final BigDecimal weekendMultiplier;

    public WeekendPricing() {
        this(new BigDecimal("1.20"));
    }

    @org.springframework.beans.factory.annotation.Autowired
    public WeekendPricing(PricingConfiguration configuration) {
        this(toWeekendMultiplier(configuration.getWeekendIncreasePercent()));
    }

    public WeekendPricing(BigDecimal weekendMultiplier) {
        if (weekendMultiplier == null || weekendMultiplier.compareTo(BigDecimal.ONE) < 0) {
            throw new IllegalArgumentException("Pengali akhir pekan minimal 1.00.");
        }
        this.weekendMultiplier = weekendMultiplier;
    }

    private static BigDecimal toWeekendMultiplier(BigDecimal increasePercent) {
        if (increasePercent == null || increasePercent.compareTo(BigDecimal.ZERO) < 0
                || increasePercent.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Kenaikan akhir pekan harus antara 0% sampai 100%.");
        }
        return BigDecimal.ONE.add(increasePercent.divide(BigDecimal.valueOf(100)));
    }

    @Override
    public String getCode() {
        return "WEEKEND";
    }

    @Override
    public String getDisplayName() {
        return "Akhir Pekan";
    }

    @Override
    public String getDescription() {
        return "Tarif x" + weekendMultiplier.stripTrailingZeros().toPlainString() + " untuk malam Sabtu & Minggu";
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
        return dateRange.eachNight().stream()
                .map(date -> {
                    boolean weekend = date.getDayOfWeek() == DayOfWeek.SATURDAY
                            || date.getDayOfWeek() == DayOfWeek.SUNDAY;
                    if (weekend) {
                        BigDecimal price = base.multiply(weekendMultiplier).setScale(0, RoundingMode.HALF_UP);
                        return new NightlyPrice(date, base, price, "Tarif akhir pekan");
                    }
                    return new NightlyPrice(date, base, base, "Tarif reguler");
                })
                .toList();
    }
}
