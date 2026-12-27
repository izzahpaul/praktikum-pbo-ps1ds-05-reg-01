package com.sakuraonsen.service;

import com.sakuraonsen.model.Booking;
import com.sakuraonsen.model.BookingStatus;
import com.sakuraonsen.model.CodeGenerator;
import com.sakuraonsen.model.Invoice;
import com.sakuraonsen.model.Payment;
import com.sakuraonsen.model.Receptionist;
import com.sakuraonsen.payment.PaymentMethod;
import com.sakuraonsen.payment.PaymentReceipt;
import com.sakuraonsen.repository.BookingRepository;
import com.sakuraonsen.repository.InvoiceRepository;
import com.sakuraonsen.repository.PaymentRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Layanan penagihan, pencatatan pembayaran (DP/pelunasan), dan penerbitan invoice.
 */
@Service
public class BillingService {

    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final Map<String, PaymentMethod> paymentMethods;
    private final Clock clock;

    public BillingService(BookingRepository bookingRepository,
                          PaymentRepository paymentRepository,
                          InvoiceRepository invoiceRepository,
                          List<PaymentMethod> methods,
                          Clock clock) {
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentMethods = methods.stream()
                .collect(Collectors.toMap(m -> m.getCode().toUpperCase(), Function.identity()));
        this.clock = clock;
    }

    public List<PaymentMethod> getAvailablePaymentMethods() {
        return paymentMethods.values().stream()
                .sorted(Comparator.comparing(PaymentMethod::getCode))
                .toList();
    }

    public Payment recordPayment(String bookingCode, BigDecimal amount, BigDecimal tenderedAmount,
                                 String methodCode, Receptionist receptionist) {
        if (receptionist == null) {
            throw new BusinessValidationException("Petugas penerima pembayaran wajib terautentikasi.");
        }
        Booking booking = bookingRepository.findByBookingCode(bookingCode)
                .orElseThrow(() -> new ResourceNotFoundException("Reservasi " + bookingCode + " tidak ditemukan."));
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BusinessValidationException("Tidak dapat menerima pembayaran untuk reservasi yang dibatalkan.");
        }
        if (methodCode == null || methodCode.isBlank()) {
            throw new BusinessValidationException("Metode pembayaran wajib dipilih.");
        }
        PaymentMethod method = paymentMethods.get(methodCode.trim().toUpperCase());
        if (method == null) {
            throw new BusinessValidationException("Metode pembayaran tidak dikenal: " + methodCode);
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException("Nominal pembayaran harus lebih dari nol.");
        }
        BigDecimal remaining = booking.getRemainingBalance();
        if (remaining.compareTo(BigDecimal.ZERO) == 0) {
            throw new BusinessValidationException("Reservasi ini sudah lunas.");
        }
        if (amount.compareTo(remaining) > 0) {
            throw new BusinessValidationException("Nominal pembayaran melebihi sisa tagihan (Rp "
                    + remaining.toPlainString() + ").");
        }

        PaymentReceipt receipt;
        try {
            receipt = method.processPayment(amount, tenderedAmount);
        } catch (IllegalArgumentException ex) {
            throw new BusinessValidationException(ex.getMessage());
        }

        Payment payment = new Payment(
                null,
                booking,
                receipt.appliedAmount(),
                receipt.tenderedAmount(),
                receipt.changeAmount(),
                method,
                receipt.referenceCode(),
                LocalDateTime.now(clock),
                receptionist
        );
        booking.addPayment(payment);
        Payment saved = paymentRepository.save(payment);
        bookingRepository.save(booking);
        getOrCreateInvoice(bookingCode);
        return saved;
    }

    public Invoice getOrCreateInvoice(String bookingCode) {
        Booking booking = bookingRepository.findByBookingCode(bookingCode)
                .orElseThrow(() -> new ResourceNotFoundException("Reservasi " + bookingCode + " tidak ditemukan."));
        Invoice existing = invoiceRepository.findByBookingCode(booking.getBookingCode()).orElse(null);
        BigDecimal currentTotal = booking.calculateTotal();
        if (existing != null && existing.getTotal().compareTo(currentTotal) == 0) {
            return existing;
        }
        String invoiceNumber = (existing != null)
                ? existing.getInvoiceNumber()
                : CodeGenerator.nextInvoiceNumber(LocalDate.now(clock));
        Invoice invoice = new Invoice(invoiceNumber, booking, LocalDateTime.now(clock));
        booking.attachInvoice(invoice);
        invoiceRepository.save(invoice);
        bookingRepository.save(booking);
        return invoice;
    }
}
