package com.sakuraonsen.web.dto;

import com.sakuraonsen.pricing.NightlyPrice;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record QuoteResponse(
        RoomDto room,
        LocalDate checkIn,
        LocalDate checkOut,
        int nights,
        String strategyCode,
        String strategyName,
        String strategyDescription,
        List<NightlyPrice> breakdown,
        BigDecimal total
) {
}
