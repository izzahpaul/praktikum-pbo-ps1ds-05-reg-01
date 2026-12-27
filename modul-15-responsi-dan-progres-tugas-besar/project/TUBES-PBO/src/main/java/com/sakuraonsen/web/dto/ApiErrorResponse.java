package com.sakuraonsen.web.dto;

import java.time.LocalDateTime;

/**
 * Format respons error terstandar untuk seluruh endpoint REST.
 */
public record ApiErrorResponse(
        int status,
        String error,
        String message,
        LocalDateTime timestamp
) {
    public static ApiErrorResponse of(int status, String error, String message) {
        return new ApiErrorResponse(status, error, message, LocalDateTime.now());
    }
}
