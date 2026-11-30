package org.example.inventory.query;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

interface ProductRepository extends JpaRepository<ProductView, String> {
    List<ProductView> findAllByDeletedFalse();
    Optional<ProductView> findByIdAndDeletedFalse(String id);
}
