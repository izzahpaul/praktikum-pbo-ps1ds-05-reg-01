package com.sakuraonsen.web.dto;

import com.sakuraonsen.model.Booking;
import com.sakuraonsen.pricing.NightlyPrice;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record BookingDto(
        String bookingCode,
        Long customerId,
        String customerName,
        String customerPhone,
        Long roomId,
        String roomNumber,
        String roomType,
        LocalDate checkIn,
        LocalDate checkOut,
        int nights,
        int guests,
        String status,
        String statusDisplay,
        String pricingStrategyCode,
        String pricingStrategyName,
        BigDecimal discountPercent,
        BigDecimal total,
        BigDecimal totalPaid,
        BigDecimal remainingBalance,
        boolean paidInFull,
        String createdBy,
        LocalDateTime createdAt,
        String cancelReason,
        List<NightlyPrice> breakdown
) {
    public static BookingDto from(Booking booking) {
        return new BookingDto(
                booking.getBookingCode(),
                booking.getCustomer().getCustomerId(),
                booking.getCustomer().getName(),
                booking.getCustomer().getPhone(),
                booking.getRoom().getRoomId(),
                booking.getRoom().getRoomNumber(),
                booking.getRoom().getRoomType(),
                booking.getCheckIn(),
                booking.getCheckOut(),
                booking.getDateRange().nights(),
                booking.getGuests(),
                booking.getStatus().name(),
                booking.getStatus().getDisplayName(),
                booking.getPricingStrategy().getCode(),
                booking.getPricingStrategy().getDisplayName(),
                booking.getDiscountPercent(),
                booking.calculateTotal(),
                booking.getTotalPaid(),
                booking.getRemainingBalance(),
                booking.isPaidInFull(),
                booking.getCreatedBy().getFullName(),
                booking.getCreatedAt(),
                booking.getCancelReason(),
                booking.getNightlyBreakdown()
        );
    }
}
