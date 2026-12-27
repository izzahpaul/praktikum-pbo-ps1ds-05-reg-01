package com.sakuraonsen.web.controller;

import com.sakuraonsen.model.Booking;
import com.sakuraonsen.model.BookingStatus;
import com.sakuraonsen.model.Invoice;
import com.sakuraonsen.model.Payment;
import com.sakuraonsen.model.Receptionist;
import com.sakuraonsen.service.AuthService;
import com.sakuraonsen.service.BillingService;
import com.sakuraonsen.service.QuoteResult;
import com.sakuraonsen.service.ReservationService;
import com.sakuraonsen.web.dto.*;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class BookingApiController {

    private final ReservationService reservationService;
    private final BillingService billingService;
    private final AuthService authService;

    public BookingApiController(ReservationService reservationService,
                                BillingService billingService,
                                AuthService authService) {
        this.reservationService = reservationService;
        this.billingService = billingService;
        this.authService = authService;
    }

    @PostMapping("/quote")
    public Map<String, Object> quote(@Valid @RequestBody QuoteRequest request) {
        QuoteResult quote = reservationService.quotePrice(
                request.roomId(),
                request.checkIn(),
                request.checkOut(),
                request.pricingStrategy(),
                request.discountPercent()
        );
        return Map.of(
                "roomNumber", quote.room().getRoomNumber(),
                "roomType", quote.room().getRoomType(),
                "nights", quote.dateRange().nights(),
                "strategyCode", quote.strategy().getCode(),
                "strategyName", quote.strategy().getDisplayName(),
                "discountPercent", quote.discountPercent(),
                "breakdown", quote.breakdown(),
                "total", quote.total()
        );
    }

    @GetMapping("/bookings")
    public List<BookingDto> searchBookings(
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String q) {
        return reservationService.searchBookings(status, from, to, q).stream()
                .map(BookingDto::from)
                .toList();
    }

    @PostMapping("/bookings")
    public ResponseEntity<BookingDto> createBooking(@Valid @RequestBody BookingRequest request,
                                                    Authentication authentication) {
        Receptionist receptionist = authService.getReceptionistByUsername(authentication.getName());
        Booking created = reservationService.createBooking(
                request.customerId(),
                request.roomId(),
                request.checkIn(),
                request.checkOut(),
                request.guests(),
                request.pricingStrategy(),
                request.discountPercent(),
                receptionist
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(BookingDto.from(created));
    }

    @GetMapping("/bookings/{code}")
    public BookingDto getBooking(@PathVariable String code) {
        return BookingDto.from(reservationService.getBookingByCode(code));
    }

    @PutMapping("/bookings/{code}")
    public BookingDto updateBooking(@PathVariable String code, @Valid @RequestBody BookingRequest request) {
        Booking updated = reservationService.updateBooking(
                code,
                request.roomId(),
                request.checkIn(),
                request.checkOut(),
                request.guests(),
                request.pricingStrategy(),
                request.discountPercent()
        );
        return BookingDto.from(updated);
    }

    @PostMapping("/bookings/{code}/cancel")
    public BookingDto cancelBooking(@PathVariable String code, @Valid @RequestBody CancelBookingRequest request) {
        return BookingDto.from(reservationService.cancelBooking(code, request.reason()));
    }

    @PostMapping("/bookings/{code}/check-in")
    public BookingDto checkIn(@PathVariable String code) {
        return BookingDto.from(reservationService.checkIn(code));
    }

    @PostMapping("/bookings/{code}/check-out")
    public BookingDto checkOut(@PathVariable String code,
                               @RequestParam(defaultValue = "false") boolean confirmUnpaid) {
        return BookingDto.from(reservationService.checkOut(code, confirmUnpaid));
    }

    @PostMapping("/bookings/{code}/payments")
    public ResponseEntity<InvoiceDto.PaymentItemDto> recordPayment(@PathVariable String code,
                                                                   @Valid @RequestBody PaymentRequest request,
                                                                   Authentication authentication) {
        Receptionist receptionist = authService.getReceptionistByUsername(authentication.getName());
        Payment payment = billingService.recordPayment(
                code,
                request.amount(),
                request.tenderedAmount(),
                request.method(),
                receptionist
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(InvoiceDto.PaymentItemDto.from(payment));
    }

    @GetMapping("/invoices/{code}")
    public InvoiceDto getInvoice(@PathVariable String code) {
        Invoice invoice = billingService.getOrCreateInvoice(code);
        return InvoiceDto.from(invoice);
    }
}
