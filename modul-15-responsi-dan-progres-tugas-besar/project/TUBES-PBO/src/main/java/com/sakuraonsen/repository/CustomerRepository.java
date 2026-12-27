package com.sakuraonsen.repository;

import com.sakuraonsen.model.Customer;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Repository data tamu hotel.
 */
@Repository
public class CustomerRepository extends InMemoryRepository<Customer> {

    private final AtomicLong idGenerator = new AtomicLong(1);

    public CustomerRepository() {
        super(customer -> String.valueOf(customer.getCustomerId()));
    }

    @Override
    public Customer save(Customer customer) {
        if (customer.getCustomerId() == null) {
            customer.setCustomerId(idGenerator.getAndIncrement());
        } else {
            idGenerator.updateAndGet(cur -> Math.max(cur, customer.getCustomerId() + 1));
        }
        return super.save(customer);
    }

    public Optional<Customer> findByCustomerId(Long customerId) {
        return customerId == null ? Optional.empty() : findById(String.valueOf(customerId));
    }

    public Optional<Customer> findByIdentityNumber(String identityNumber) {
        if (identityNumber == null || identityNumber.isBlank()) {
            return Optional.empty();
        }
        String normalized = identityNumber.trim().toLowerCase();
        return findAll().stream()
                .filter(c -> c.getIdentityNumber().toLowerCase().equals(normalized))
                .findFirst();
    }

    public List<Customer> search(String query) {
        if (query == null || query.isBlank()) {
            return findAll();
        }
        String q = query.trim().toLowerCase();
        return findAll().stream()
                .filter(c -> c.getName().toLowerCase().contains(q)
                        || c.getPhone().toLowerCase().contains(q)
                        || c.getIdentityNumber().toLowerCase().contains(q)
                        || c.getEmail().toLowerCase().contains(q))
                .toList();
    }
}
