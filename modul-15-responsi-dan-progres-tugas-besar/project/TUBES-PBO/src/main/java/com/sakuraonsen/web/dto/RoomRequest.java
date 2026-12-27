package com.sakuraonsen.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record RoomRequest(
        @NotBlank(message = "Tipe kamar wajib dipilih.") String roomType,
        @NotBlank(message = "Nomor kamar wajib diisi.") String roomNumber,
        @NotNull(message = "Harga dasar wajib diisi.")
        @DecimalMin(value = "0", message = "Harga dasar tidak boleh negatif.") BigDecimal basePrice,
        @Min(value = 1, message = "Kapasitas minimal 1 tamu.") int capacity,
        Integer jumlahRuang,
        Boolean aksesLounge
) {
}
