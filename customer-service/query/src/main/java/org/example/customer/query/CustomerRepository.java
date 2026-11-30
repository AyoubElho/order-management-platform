package org.example.customer.query;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

interface CustomerRepository extends JpaRepository<CustomerView, String> {
    List<CustomerView> findAllByDeletedFalse();
    Optional<CustomerView> findByIdAndDeletedFalse(String id);
}
