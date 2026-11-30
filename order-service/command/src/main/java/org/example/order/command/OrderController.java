package org.example.order.command;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.modelling.command.AggregateNotFoundException;
import org.example.order.common.OrderLine;
import org.example.order.common.OrderStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/orders")
class OrderController {
    private final CommandGateway commands;
    private final OrderReferences references;

    OrderController(CommandGateway commands, OrderReferences references) {
        this.commands = commands;
        this.references = references;
    }

    record LineRequest(@NotNull UUID productId, @NotNull @Min(1) @Max(100000) Integer quantity,
                       @NotNull @DecimalMin("0.0") @DecimalMax("100.0") @Digits(integer = 3, fraction = 2) BigDecimal discount) { }
    record CreateRequest(@NotNull UUID customerId, @NotBlank @Size(max = 255) String deliveryAddress,
                         @NotEmpty @Size(max = 100) List<@NotNull @Valid LineRequest> lines) { }
    record StatusRequest(@NotNull OrderStatus status) { }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, String> create(@Valid @RequestBody CreateRequest request) {
        if (request.lines().stream().map(LineRequest::productId).collect(java.util.stream.Collectors.toSet()).size() != request.lines().size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A product may appear only once");
        }
        references.requireCustomer(request.customerId());
        List<OrderLine> lines = request.lines().stream()
                .map(line -> new OrderLine(UUID.randomUUID().toString(), line.productId().toString(), line.quantity(),
                        references.productPrice(line.productId(), line.quantity()), line.discount()))
                .toList();
        String id = UUID.randomUUID().toString();
        commands.sendAndWait(new CreateOrder(id, request.customerId().toString(), Instant.now(), request.deliveryAddress(), lines));
        return Map.of("id", id);
    }

    @PatchMapping("/{id}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changeStatus(@PathVariable UUID id, @Valid @RequestBody StatusRequest request) {
        try {
            commands.sendAndWait(new ChangeOrderStatus(id.toString(), request.status(), Instant.now()));
        } catch (AggregateNotFoundException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found", e);
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        }
    }
}
