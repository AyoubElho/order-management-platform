package org.example.inventory.query;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
class InventoryQueryController {
    private final CategoryRepository categories;
    private final ProductRepository products;

    InventoryQueryController(CategoryRepository categories, ProductRepository products) {
        this.categories = categories;
        this.products = products;
    }

    @GetMapping("/categories")
    List<CategoryView> categories() { return categories.findAll(); }

    @GetMapping("/categories/{id}")
    CategoryView category(@PathVariable UUID id) {
        return categories.findById(id.toString())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
    }

    @GetMapping("/products")
    List<ProductView> products() { return products.findAllByDeletedFalse(); }

    @GetMapping("/products/{id}")
    ProductView product(@PathVariable UUID id) {
        return products.findByIdAndDeletedFalse(id.toString())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }
}
