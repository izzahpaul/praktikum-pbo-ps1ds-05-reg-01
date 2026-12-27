package com.sakuraonsen.web.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentDto(
        Long paymentId,
        String bookingCode,
        BigDecimal amount,
        BigDecimal tenderedAmount,
        BigDecimal changeAmount,
        String methodCode,
        String methodName,
        String referenceCode,
        LocalDateTime paidAt,
        String receivedByName
) {
}
