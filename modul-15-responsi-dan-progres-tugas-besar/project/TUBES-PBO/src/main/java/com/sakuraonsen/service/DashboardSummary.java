package com.sakuraonsen.service;

import com.sakuraonsen.model.Booking;

import java.time.LocalDate;
import java.util.List;

/**
 * Ringkasan operasional harian meja depan untuk dashboard resepsionis.
 */
public record DashboardSummary(
        LocalDate date,
        int arrivalsCount,
        int departuresCount,
        int stayingCount,
        int availableRoomsCount,
        int bookableRoomsCount,
        int occupiedRoomsCount,
        double occupancyPercent,
        List<Booking> arrivalsToday,
        List<Booking> departuresToday,
        List<Booking> stayingGuests
) {
}
