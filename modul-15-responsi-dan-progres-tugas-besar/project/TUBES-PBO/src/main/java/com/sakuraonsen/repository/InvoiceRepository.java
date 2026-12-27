package com.sakuraonsen.repository;

import com.sakuraonsen.model.Invoice;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository dokumen invoice.
 */
@Repository
public class InvoiceRepository extends InMemoryRepository<Invoice> {

    public InvoiceRepository() {
        super(Invoice::getInvoiceNumber);
    }

    public Optional<Invoice> findByBookingCode(String bookingCode) {
        if (bookingCode == null || bookingCode.isBlank()) {
            return Optional.empty();
        }
        return findAll().stream()
                .filter(inv -> inv.getBooking().getBookingCode().equals(bookingCode.trim()))
                .findFirst();
    }
}
