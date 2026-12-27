package com.sakuraonsen.web.controller;

import com.sakuraonsen.model.Customer;
import com.sakuraonsen.service.CustomerService;
import com.sakuraonsen.web.dto.CustomerDto;
import com.sakuraonsen.web.dto.CustomerRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
public class CustomerApiController {

    private final CustomerService customerService;

    public CustomerApiController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping
    public List<CustomerDto> search(@RequestParam(required = false) String q) {
        return customerService.searchCustomers(q).stream()
                .map(CustomerDto::from)
                .toList();
    }

    @PostMapping
    public ResponseEntity<CustomerDto> create(@Valid @RequestBody CustomerRequest request) {
        Customer created = customerService.createCustomer(
                request.name(),
                request.identityNumber(),
                request.phone(),
                request.email(),
                request.notes()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(CustomerDto.from(created));
    }

    @PutMapping("/{id}")
    public CustomerDto update(@PathVariable Long id, @Valid @RequestBody CustomerRequest request) {
        Customer updated = customerService.updateCustomer(
                id,
                request.name(),
                request.identityNumber(),
                request.phone(),
                request.email(),
                request.notes()
        );
        return CustomerDto.from(updated);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        customerService.deleteCustomer(id);
    }
}
