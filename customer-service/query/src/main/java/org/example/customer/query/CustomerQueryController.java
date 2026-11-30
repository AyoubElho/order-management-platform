package org.example.customer.query;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/customers")
class CustomerQueryController {
    private final CustomerRepository customers;

    CustomerQueryController(CustomerRepository customers) { this.customers = customers; }

    @GetMapping
    List<CustomerView> list() { return customers.findAllByDeletedFalse(); }

    @GetMapping("/{id}")
    CustomerView get(@PathVariable UUID id) {
        return customers.findByIdAndDeletedFalse(id.toString())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));
    }
}
