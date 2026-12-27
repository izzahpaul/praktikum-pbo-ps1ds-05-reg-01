package com.sakuraonsen.service;

import com.sakuraonsen.model.Booking;
import com.sakuraonsen.model.Customer;
import com.sakuraonsen.repository.BookingRepository;
import com.sakuraonsen.repository.CustomerRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Layanan manajemen data tamu, pencarian cepat, dan validasi penghapusan.
 */
@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final BookingRepository bookingRepository;

    public CustomerService(CustomerRepository customerRepository, BookingRepository bookingRepository) {
        this.customerRepository = customerRepository;
        this.bookingRepository = bookingRepository;
    }

    public List<Customer> searchCustomers(String query) {
        return customerRepository.search(query);
    }

    public Customer getCustomerById(Long customerId) {
        return customerRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Tamu dengan ID " + customerId + " tidak ditemukan."));
    }

    public Customer createCustomer(String name, String identityNumber, String phone, String email, String notes) {
        if (identityNumber != null && customerRepository.findByIdentityNumber(identityNumber).isPresent()) {
            throw new ConflictException("Nomor identitas " + identityNumber.trim() + " sudah terdaftar atas tamu lain.");
        }
        try {
            Customer customer = new Customer(null, name, identityNumber, phone, email, notes);
            return customerRepository.save(customer);
        } catch (IllegalArgumentException ex) {
            throw new BusinessValidationException(ex.getMessage());
        }
    }

    public Customer updateCustomer(Long customerId, String name, String identityNumber,
                                   String phone, String email, String notes) {
        Customer customer = getCustomerById(customerId);
        if (identityNumber != null) {
            customerRepository.findByIdentityNumber(identityNumber)
                    .filter(other -> !other.getCustomerId().equals(customerId))
                    .ifPresent(other -> {
                        throw new ConflictException("Nomor identitas " + identityNumber.trim() + " sudah digunakan tamu lain.");
                    });
        }
        try {
            customer.updateProfile(name, identityNumber, phone, email, notes);
            return customerRepository.save(customer);
        } catch (IllegalArgumentException ex) {
            throw new BusinessValidationException(ex.getMessage());
        }
    }

    public void deleteCustomer(Long customerId) {
        Customer customer = getCustomerById(customerId);
        List<Booking> bookings = bookingRepository.findByCustomerId(customerId);
        boolean hasActive = bookings.stream().anyMatch(b -> b.getStatus().isActiveOrUpcoming());
        if (hasActive) {
            throw new ConflictException("Tamu " + customer.getName()
                    + " tidak dapat dihapus karena memiliki reservasi aktif atau mendatang.");
        }
        customerRepository.deleteById(String.valueOf(customer.getCustomerId()));
    }
}
