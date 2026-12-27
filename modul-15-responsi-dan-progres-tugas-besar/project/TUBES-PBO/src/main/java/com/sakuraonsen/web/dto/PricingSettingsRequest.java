package com.sakuraonsen.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record PricingSettingsRequest(
        @NotNull @DecimalMin(value = "0.01") BigDecimal standardBasePrice,
        @NotNull @DecimalMin(value = "0.01") BigDecimal deluxeBasePrice,
        @NotNull @DecimalMin(value = "0.01") BigDecimal suiteBasePrice,
        @NotNull @DecimalMin(value = "0") @DecimalMax(value = "100") BigDecimal weekendIncreasePercent
) {
}
