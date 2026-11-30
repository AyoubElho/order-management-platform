package org.example.order.query;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/orders")
class OrderQueryController {
    private final OrderRepository orders;
    OrderQueryController(OrderRepository orders) { this.orders = orders; }

    @GetMapping
    List<OrderView> list() { return orders.findAll(); }

    @GetMapping("/{id}")
    OrderView get(@PathVariable UUID id) {
        return orders.findById(id.toString())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
    }
}
