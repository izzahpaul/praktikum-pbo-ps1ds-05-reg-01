package com.sakuraonsen.repository;

import com.sakuraonsen.model.Payment;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Repository catatan pembayaran tamu.
 */
@Repository
public class PaymentRepository extends InMemoryRepository<Payment> {

    private final AtomicLong idGenerator = new AtomicLong(1);

    public PaymentRepository() {
        super(payment -> String.valueOf(payment.getPaymentId()));
    }

    @Override
    public Payment save(Payment payment) {
        if (payment.getPaymentId() == null) {
            payment.setPaymentId(idGenerator.getAndIncrement());
        } else {
            idGenerator.updateAndGet(cur -> Math.max(cur, payment.getPaymentId() + 1));
        }
        return super.save(payment);
    }

    public List<Payment> findByBookingCode(String bookingCode) {
        if (bookingCode == null || bookingCode.isBlank()) {
            return List.of();
        }
        return findAll().stream()
                .filter(p -> p.getBooking().getBookingCode().equals(bookingCode.trim()))
                .toList();
    }
}
