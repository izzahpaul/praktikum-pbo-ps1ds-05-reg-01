package com.sakuraonsen.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record PaymentRequest(
        @NotNull(message = "Nominal pembayaran wajib diisi.")
        @DecimalMin(value = "1", message = "Nominal pembayaran minimal Rp 1.") BigDecimal amount,
        BigDecimal tenderedAmount,
        @NotBlank(message = "Metode pembayaran wajib dipilih.") String method
) {
}
