package com.sakuraonsen.web.dto;

import java.time.LocalDate;
import java.util.List;

public record DashboardDto(
        LocalDate date,
        int arrivalsCount,
        int departuresCount,
        int stayingCount,
        int availableRoomsCount,
        int bookableRoomsCount,
        int occupiedRoomsCount,
        double occupancyPercent,
        List<BookingDto> arrivalsToday,
        List<BookingDto> departuresToday,
        List<BookingDto> stayingGuests
) {
}
