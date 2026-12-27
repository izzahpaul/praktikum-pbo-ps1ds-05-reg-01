package com.sakuraonsen.web.dto;

import jakarta.validation.constraints.NotBlank;

public record CancelBookingRequest(
        @NotBlank(message = "Alasan pembatalan wajib diisi.") String reason
) {
}
