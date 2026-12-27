package com.sakuraonsen.web.controller;

import com.sakuraonsen.service.DashboardSummary;
import com.sakuraonsen.service.ReservationService;
import com.sakuraonsen.web.dto.BookingDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardApiController {

    private final ReservationService reservationService;

    public DashboardApiController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping("/today")
    public Map<String, Object> today() {
        DashboardSummary summary = reservationService.getDashboardToday();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("date", summary.date());
        result.put("arrivalsCount", summary.arrivalsCount());
        result.put("departuresCount", summary.departuresCount());
        result.put("stayingCount", summary.stayingCount());
        result.put("availableRoomsCount", summary.availableRoomsCount());
        result.put("bookableRoomsCount", summary.bookableRoomsCount());
        result.put("occupiedRoomsCount", summary.occupiedRoomsCount());
        result.put("occupancyPercent", summary.occupancyPercent());
        result.put("arrivalsToday", summary.arrivalsToday().stream().map(BookingDto::from).toList());
        result.put("departuresToday", summary.departuresToday().stream().map(BookingDto::from).toList());
        result.put("stayingGuests", summary.stayingGuests().stream().map(BookingDto::from).toList());
        return result;
    }
}
