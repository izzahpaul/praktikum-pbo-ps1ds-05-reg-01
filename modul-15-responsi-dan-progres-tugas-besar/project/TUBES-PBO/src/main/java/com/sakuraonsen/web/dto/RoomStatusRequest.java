package com.sakuraonsen.web.dto;

import com.sakuraonsen.model.RoomStatus;
import jakarta.validation.constraints.NotNull;

public record RoomStatusRequest(
        @NotNull(message = "Status kamar wajib dipilih.") RoomStatus status
) {
}
