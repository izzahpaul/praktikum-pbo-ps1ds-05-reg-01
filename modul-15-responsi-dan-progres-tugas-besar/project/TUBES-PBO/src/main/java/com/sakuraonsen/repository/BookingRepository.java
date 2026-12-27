package com.sakuraonsen.repository;

import com.sakuraonsen.model.Booking;
import com.sakuraonsen.model.BookingStatus;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Repository data reservasi hotel.
 */
@Repository
public class BookingRepository extends InMemoryRepository<Booking> {

    public BookingRepository() {
        super(Booking::getBookingCode);
    }

    public Optional<Booking> findByBookingCode(String bookingCode) {
        return bookingCode == null ? Optional.empty() : findById(bookingCode.trim());
    }

    public List<Booking> findByRoomId(Long roomId) {
        if (roomId == null) {
            return List.of();
        }
        return findAll().stream()
                .filter(b -> b.getRoom().getRoomId() != null && b.getRoom().getRoomId().equals(roomId))
                .toList();
    }

    public List<Booking> findByCustomerId(Long customerId) {
        if (customerId == null) {
            return List.of();
        }
        return findAll().stream()
                .filter(b -> b.getCustomer().getCustomerId() != null
                        && b.getCustomer().getCustomerId().equals(customerId))
                .sorted(Comparator.comparing(Booking::getCheckIn).reversed())
                .toList();
    }

    public List<Booking> search(BookingStatus status, LocalDate from, LocalDate to, String query) {
        String q = (query == null) ? "" : query.trim().toLowerCase();
        return findAll().stream()
                .filter(b -> status == null || b.getStatus() == status)
                .filter(b -> from == null || !b.getCheckOut().isBefore(from))
                .filter(b -> to == null || !b.getCheckIn().isAfter(to))
                .filter(b -> q.isEmpty()
                        || b.getBookingCode().toLowerCase().contains(q)
                        || b.getCustomer().getName().toLowerCase().contains(q)
                        || b.getRoom().getRoomNumber().toLowerCase().contains(q))
                .sorted(Comparator.comparing(Booking::getCheckIn).reversed()
                        .thenComparing(Booking::getCreatedAt, Comparator.reverseOrder()))
                .toList();
    }
}
