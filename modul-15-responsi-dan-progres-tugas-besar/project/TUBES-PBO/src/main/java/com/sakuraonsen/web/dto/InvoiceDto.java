package com.sakuraonsen.web.dto;

import com.sakuraonsen.model.Invoice;
import com.sakuraonsen.model.Payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record InvoiceDto(
        String invoiceNumber,
        String bookingCode,
        String customerName,
        String roomNumber,
        String roomType,
        BigDecimal total,
        BigDecimal totalPaid,
        BigDecimal remainingBalance,
        LocalDateTime issuedAt,
        List<PaymentItemDto> payments
) {
    public record PaymentItemDto(
            Long paymentId,
            BigDecimal amount,
            BigDecimal tenderedAmount,
            BigDecimal changeAmount,
            String methodCode,
            String methodName,
            String referenceCode,
            LocalDateTime paidAt,
            String receivedBy
    ) {
        public static PaymentItemDto from(Payment payment) {
            return new PaymentItemDto(
                    payment.getPaymentId(),
                    payment.getAmount(),
                    payment.getTenderedAmount(),
                    payment.getChangeAmount(),
                    payment.getMethod().getCode(),
                    payment.getMethod().getDisplayName(),
                    payment.getReferenceCode(),
                    payment.getPaidAt(),
                    payment.getReceivedBy().getFullName()
            );
        }
    }

    public static InvoiceDto from(Invoice invoice) {
        var booking = invoice.getBooking();
        return new InvoiceDto(
                invoice.getInvoiceNumber(),
                booking.getBookingCode(),
                booking.getCustomer().getName(),
                booking.getRoom().getRoomNumber(),
                booking.getRoom().getRoomType(),
                invoice.getTotal(),
                booking.getTotalPaid(),
                booking.getRemainingBalance(),
                invoice.getIssuedAt(),
                booking.getPayments().stream().map(PaymentItemDto::from).toList()
        );
    }
}
