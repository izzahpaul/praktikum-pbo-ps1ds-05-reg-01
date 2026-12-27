package com.sakuraonsen.model;

import com.sakuraonsen.pricing.NightlyPrice;
import com.sakuraonsen.pricing.PricingStrategy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Entitas reservasi tamu yang mengoordinasikan kamar, rentang menginap, strategi harga, dan pembayaran.
 */
public class Booking {

    private final String bookingCode;
    private final Customer customer;
    private Room room;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private int guests;
    private BookingStatus status;
    private PricingStrategy pricingStrategy;
    private BigDecimal discountPercent;
    private List<NightlyPrice> nightlyBreakdown;
    private final Receptionist createdBy;
    private final LocalDateTime createdAt;
    private String cancelReason;
    private final List<Payment> payments = new ArrayList<>();
    private Invoice invoice;

    public Booking(String bookingCode, Customer customer, Room room,
                   DateRange dateRange, int guests, PricingStrategy pricingStrategy,
                   Receptionist createdBy, LocalDateTime createdAt) {
        this(bookingCode, customer, room, dateRange, guests, pricingStrategy, createdBy, createdAt,
                BigDecimal.ZERO, initialBreakdown(room, dateRange, pricingStrategy));
    }

    public Booking(String bookingCode, Customer customer, Room room,
                   DateRange dateRange, int guests, PricingStrategy pricingStrategy,
                   Receptionist createdBy, LocalDateTime createdAt,
                   BigDecimal discountPercent, List<NightlyPrice> nightlyBreakdown) {
        this(bookingCode, customer, room, dateRange, guests, BookingStatus.CONFIRMED,
                pricingStrategy, createdBy, createdAt, null, discountPercent, nightlyBreakdown);
    }

    private Booking(String bookingCode, Customer customer, Room room,
                    DateRange dateRange, int guests, BookingStatus status,
                    PricingStrategy pricingStrategy, Receptionist createdBy,
                    LocalDateTime createdAt, String cancelReason,
                    BigDecimal discountPercent, List<NightlyPrice> nightlyBreakdown) {
        if (bookingCode == null || bookingCode.isBlank()) {
            throw new IllegalArgumentException("Kode booking wajib diisi.");
        }
        if (customer == null) {
            throw new IllegalArgumentException("Tamu wajib ditentukan.");
        }
        if (room == null) {
            throw new IllegalArgumentException("Kamar wajib ditentukan.");
        }
        if (dateRange == null) {
            throw new IllegalArgumentException("Rentang tanggal wajib ditentukan.");
        }
        if (pricingStrategy == null) {
            throw new IllegalArgumentException("Strategi harga wajib ditentukan.");
        }
        if (createdBy == null) {
            throw new IllegalArgumentException("Petugas pembuat reservasi wajib tercatat.");
        }
        if (createdAt == null) {
            throw new IllegalArgumentException("Waktu pembuatan reservasi wajib tercatat.");
        }
        if (status == null) {
            throw new IllegalArgumentException("Status booking tidak boleh kosong.");
        }
        if (discountPercent == null || discountPercent.compareTo(BigDecimal.ZERO) < 0
                || discountPercent.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Diskon harus antara 0% sampai 100%.");
        }
        if (nightlyBreakdown == null || nightlyBreakdown.size() != dateRange.nights()) {
            throw new IllegalArgumentException("Rincian harga harus tersedia untuk setiap malam reservasi.");
        }
        if (status.blocksRoom() && !room.isBookable()) {
            throw new IllegalStateException("Kamar " + room.getRoomNumber() + " sedang dalam perawatan dan tidak dapat dipesan.");
        }
        if (!room.canAccommodate(guests)) {
            throw new IllegalArgumentException("Jumlah tamu (" + guests + ") melebihi kapasitas kamar "
                    + room.getRoomNumber() + " (maks " + room.getCapacity() + ").");
        }

        this.bookingCode = bookingCode.trim();
        this.customer = customer;
        this.room = room;
        this.checkIn = dateRange.getStart();
        this.checkOut = dateRange.getEnd();
        this.guests = guests;
        this.status = status;
        this.pricingStrategy = pricingStrategy;
        this.discountPercent = discountPercent;
        this.nightlyBreakdown = List.copyOf(nightlyBreakdown);
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        this.cancelReason = cancelReason;
    }

    /**
     * Memulihkan data booking historis (misalnya untuk data awal demo).
     */
    public static Booking restore(String bookingCode, Customer customer, Room room,
                                  DateRange dateRange, int guests, BookingStatus status,
                                  PricingStrategy pricingStrategy, Receptionist createdBy,
                                  LocalDateTime createdAt, String cancelReason) {
        return restore(bookingCode, customer, room, dateRange, guests, status, pricingStrategy,
                createdBy, createdAt, cancelReason, BigDecimal.ZERO,
                initialBreakdown(room, dateRange, pricingStrategy));
    }

    public static Booking restore(String bookingCode, Customer customer, Room room,
                                  DateRange dateRange, int guests, BookingStatus status,
                                  PricingStrategy pricingStrategy, Receptionist createdBy,
                                  LocalDateTime createdAt, String cancelReason, BigDecimal discountPercent,
                                  List<NightlyPrice> nightlyBreakdown) {
        return new Booking(bookingCode, customer, room, dateRange, guests, status,
                pricingStrategy, createdBy, createdAt, cancelReason, discountPercent, nightlyBreakdown);
    }

    public BigDecimal calculateTotal() {
        return nightlyBreakdown.stream()
                .map(NightlyPrice::finalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public List<NightlyPrice> getNightlyBreakdown() {
        return nightlyBreakdown;
    }

    public DateRange getDateRange() {
        return new DateRange(checkIn, checkOut);
    }

    public void checkIn(LocalDate currentDate) {
        if (!status.canTransitionTo(BookingStatus.CHECKED_IN)) {
            throw new IllegalStateException("Check-in hanya dapat dilakukan pada reservasi berstatus CONFIRMED.");
        }
        if (currentDate == null || currentDate.isBefore(checkIn)) {
            throw new IllegalStateException("Check-in belum diizinkan sebelum tanggal kedatangan (" + checkIn + ").");
        }
        if (!room.isBookable()) {
            throw new IllegalStateException("Kamar " + room.getRoomNumber() + " sedang dalam perawatan.");
        }
        if (room.getStatus() == RoomStatus.OCCUPIED) {
            throw new IllegalStateException("Kamar " + room.getRoomNumber() + " masih berstatus OCCUPIED.");
        }
        this.status = BookingStatus.CHECKED_IN;
        this.room.changeStatus(RoomStatus.OCCUPIED);
    }

    public void checkOut() {
        if (!status.canTransitionTo(BookingStatus.CHECKED_OUT)) {
            throw new IllegalStateException("Check-out hanya dapat dilakukan pada reservasi berstatus CHECKED_IN.");
        }
        this.status = BookingStatus.CHECKED_OUT;
        this.room.changeStatus(RoomStatus.CLEANING);
    }

    public void cancel(String reason) {
        if (!status.canTransitionTo(BookingStatus.CANCELLED)) {
            throw new IllegalStateException("Pembatalan hanya dapat dilakukan pada reservasi berstatus CONFIRMED.");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Alasan pembatalan wajib diisi.");
        }
        this.status = BookingStatus.CANCELLED;
        this.cancelReason = reason.trim();
    }

    public void reschedule(Room newRoom, DateRange newRange, int newGuests, PricingStrategy newStrategy) {
        reschedule(newRoom, newRange, newGuests, newStrategy, discountPercent,
                newStrategy.calculateBreakdown(newRoom, newRange));
    }

    public void reschedule(Room newRoom, DateRange newRange, int newGuests, PricingStrategy newStrategy,
                           BigDecimal newDiscountPercent, List<NightlyPrice> newNightlyBreakdown) {
        if (status != BookingStatus.CONFIRMED) {
            throw new IllegalStateException("Perubahan jadwal atau kamar hanya diizinkan saat status CONFIRMED.");
        }
        if (newRoom == null || !newRoom.isBookable()) {
            throw new IllegalStateException("Kamar tujuan tidak tersedia untuk dipesan.");
        }
        if (newRange == null) {
            throw new IllegalArgumentException("Rentang tanggal baru wajib diisi.");
        }
        if (!newRoom.canAccommodate(newGuests)) {
            throw new IllegalArgumentException("Jumlah tamu melebihi kapasitas kamar " + newRoom.getRoomNumber() + ".");
        }
        if (newStrategy == null) {
            throw new IllegalArgumentException("Strategi harga wajib ditentukan.");
        }
        if (newDiscountPercent == null || newDiscountPercent.compareTo(BigDecimal.ZERO) < 0
                || newDiscountPercent.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Diskon harus antara 0% sampai 100%.");
        }
        if (newNightlyBreakdown == null || newNightlyBreakdown.size() != newRange.nights()) {
            throw new IllegalArgumentException("Rincian harga harus tersedia untuk setiap malam reservasi.");
        }
        this.room = newRoom;
        this.checkIn = newRange.getStart();
        this.checkOut = newRange.getEnd();
        this.guests = newGuests;
        this.pricingStrategy = newStrategy;
        this.discountPercent = newDiscountPercent;
        this.nightlyBreakdown = List.copyOf(newNightlyBreakdown);
    }

    public void addPayment(Payment payment) {
        if (payment == null) {
            throw new IllegalArgumentException("Pembayaran tidak boleh kosong.");
        }
        if (status == BookingStatus.CANCELLED) {
            throw new IllegalStateException("Tidak dapat mencatat pembayaran pada reservasi yang sudah dibatalkan.");
        }
        if (payment.getAmount().compareTo(getRemainingBalance()) > 0) {
            throw new IllegalArgumentException("Nominal pembayaran melebihi sisa tagihan.");
        }
        payments.add(payment);
    }

    public BigDecimal getTotalPaid() {
        return payments.stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getRemainingBalance() {
        BigDecimal remaining = calculateTotal().subtract(getTotalPaid());
        return remaining.compareTo(BigDecimal.ZERO) > 0 ? remaining : BigDecimal.ZERO;
    }

    public boolean isPaidInFull() {
        return getRemainingBalance().compareTo(BigDecimal.ZERO) == 0;
    }

    public void attachInvoice(Invoice invoice) {
        if (invoice == null) {
            throw new IllegalArgumentException("Invoice tidak boleh kosong.");
        }
        this.invoice = invoice;
    }

    public String getBookingCode() {
        return bookingCode;
    }

    public Customer getCustomer() {
        return customer;
    }

    public Room getRoom() {
        return room;
    }

    public LocalDate getCheckIn() {
        return checkIn;
    }

    public LocalDate getCheckOut() {
        return checkOut;
    }

    public int getGuests() {
        return guests;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public PricingStrategy getPricingStrategy() {
        return pricingStrategy;
    }

    public BigDecimal getDiscountPercent() {
        return discountPercent;
    }

    public Receptionist getCreatedBy() {
        return createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getCancelReason() {
        return cancelReason;
    }

    public List<Payment> getPayments() {
        return Collections.unmodifiableList(payments);
    }

    public Invoice getInvoice() {
        return invoice;
    }

    private static List<NightlyPrice> initialBreakdown(Room room, DateRange dateRange,
                                                       PricingStrategy pricingStrategy) {
        if (pricingStrategy == null) {
            throw new IllegalArgumentException("Strategi harga wajib ditentukan.");
        }
        return pricingStrategy.calculateBreakdown(room, dateRange);
    }
}
