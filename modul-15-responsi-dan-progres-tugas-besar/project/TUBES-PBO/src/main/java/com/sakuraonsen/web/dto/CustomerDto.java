package com.sakuraonsen.web.dto;

import com.sakuraonsen.model.Customer;

public record CustomerDto(
        Long customerId,
        String name,
        String identityNumber,
        String phone,
        String email,
        String notes,
        int totalBookings
) {
    public static CustomerDto from(Customer customer) {
        return new CustomerDto(
                customer.getCustomerId(),
                customer.getName(),
                customer.getIdentityNumber(),
                customer.getPhone(),
                customer.getEmail(),
                customer.getNotes(),
                customer.getBookings().size()
        );
    }
}
