package com.sakuraonsen.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BookingRequest(
        @NotNull(message = "Tamu wajib dipilih.") Long customerId,
        @NotNull(message = "Kamar wajib dipilih.") Long roomId,
        @NotNull(message = "Tanggal check-in wajib diisi.") LocalDate checkIn,
        @NotNull(message = "Tanggal check-out wajib diisi.") LocalDate checkOut,
        @Min(value = 1, message = "Jumlah tamu minimal 1 orang.") int guests,
        String pricingStrategy,
        @DecimalMin(value = "0", message = "Diskon minimal 0%.")
        @DecimalMax(value = "100", message = "Diskon maksimal 100%.") BigDecimal discountPercent
) {
}
