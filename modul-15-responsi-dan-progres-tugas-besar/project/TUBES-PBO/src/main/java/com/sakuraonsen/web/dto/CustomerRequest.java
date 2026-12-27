package com.sakuraonsen.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record CustomerRequest(
        @NotBlank(message = "Nama tamu wajib diisi.") String name,
        @NotBlank(message = "Nomor identitas (KTP/Paspor) wajib diisi.") String identityNumber,
        @NotBlank(message = "Nomor telepon wajib diisi.") String phone,
        @Email(message = "Format email tidak valid.") String email,
        String notes
) {
}
