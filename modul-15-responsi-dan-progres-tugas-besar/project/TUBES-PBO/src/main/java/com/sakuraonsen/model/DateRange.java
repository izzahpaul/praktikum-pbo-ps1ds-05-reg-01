package com.sakuraonsen.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Rentang tanggal menginap [start, end) dengan validasi minimal 1 malam.
 */
public final class DateRange {

    private final LocalDate start;
    private final LocalDate end;

    public DateRange(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            throw new IllegalArgumentException("Tanggal check-in dan check-out wajib diisi.");
        }
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("Tanggal check-out harus setelah tanggal check-in (minimal 1 malam).");
        }
        this.start = start;
        this.end = end;
    }

    public LocalDate getStart() {
        return start;
    }

    public LocalDate getEnd() {
        return end;
    }

    /**
     * Mengecek irisan dua rentang menginap: a.start < b.end && b.start < a.end.
     * Reservasi back-to-back (a.end == b.start) tidak dianggap overlap.
     */
    public boolean overlaps(DateRange other) {
        if (other == null) {
            return false;
        }
        return this.start.isBefore(other.end) && other.start.isBefore(this.end);
    }

    public int nights() {
        return (int) ChronoUnit.DAYS.between(start, end);
    }

    /**
     * Mengembalikan daftar tanggal malam menginap dari start (inklusif) hingga end (eksklusif).
     */
    public List<LocalDate> eachNight() {
        List<LocalDate> nights = new ArrayList<>(nights());
        LocalDate cursor = start;
        while (cursor.isBefore(end)) {
            nights.add(cursor);
            cursor = cursor.plusDays(1);
        }
        return Collections.unmodifiableList(nights);
    }

    /**
     * Mengecek apakah tanggal tertentu termasuk malam menginap pada rentang ini.
     */
    public boolean includesNight(LocalDate date) {
        if (date == null) {
            return false;
        }
        return !date.isBefore(start) && date.isBefore(end);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DateRange that)) return false;
        return Objects.equals(start, that.start) && Objects.equals(end, that.end);
    }

    @Override
    public int hashCode() {
        return Objects.hash(start, end);
    }

    @Override
    public String toString() {
        return start + " s/d " + end + " (" + nights() + " malam)";
    }
}
