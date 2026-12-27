package com.sakuraonsen.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Data tamu hotel beserta riwayat reservasinya.
 */
public class Customer {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^[+0-9][0-9\\s-]{6,20}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private Long customerId;
    private String name;
    private String identityNumber;
    private String phone;
    private String email;
    private String notes;
    private final List<Booking> bookings = new ArrayList<>();

    public Customer(Long customerId, String name, String identityNumber, String phone, String email, String notes) {
        this.customerId = customerId;
        updateProfile(name, identityNumber, phone, email, notes);
    }

    public final void updateProfile(String name, String identityNumber, String phone, String email, String notes) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Nama tamu wajib diisi.");
        }
        if (identityNumber == null || identityNumber.isBlank()) {
            throw new IllegalArgumentException("Nomor identitas (KTP/Paspor) wajib diisi.");
        }
        if (phone == null || phone.isBlank() || !PHONE_PATTERN.matcher(phone.trim()).matches()) {
            throw new IllegalArgumentException("Nomor telepon tidak valid.");
        }
        String normalizedEmail = (email == null) ? "" : email.trim();
        if (!normalizedEmail.isEmpty() && !EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            throw new IllegalArgumentException("Format email tidak valid.");
        }
        this.name = name.trim();
        this.identityNumber = identityNumber.trim();
        this.phone = phone.trim();
        this.email = normalizedEmail;
        this.notes = (notes == null) ? "" : notes.trim();
    }

    public void addBooking(Booking booking) {
        if (booking == null) {
            throw new IllegalArgumentException("Booking tidak boleh kosong.");
        }
        if (!bookings.contains(booking)) {
            bookings.add(booking);
        }
    }

    public boolean hasActiveOrUpcomingBookings() {
        return bookings.stream().anyMatch(b -> b.getStatus().isActiveOrUpcoming());
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public String getName() {
        return name;
    }

    public String getIdentityNumber() {
        return identityNumber;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getNotes() {
        return notes;
    }

    public List<Booking> getBookings() {
        return Collections.unmodifiableList(bookings);
    }
}
