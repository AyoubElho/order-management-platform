package org.example.inventory.command;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.modelling.command.AggregateNotFoundException;
import org.example.inventory.common.ProductStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@RestController
class InventoryController {
    private final CommandGateway commands;

    InventoryController(CommandGateway commands) { this.commands = commands; }

    record CategoryRequest(@NotBlank @Size(max = 255) String name,
                           @NotBlank @Size(max = 255) String description) { }
    record ProductRequest(@NotBlank @Size(max = 255) String name,
                          @NotNull UUID categoryId,
                          @NotNull @DecimalMin("0.0") @Digits(integer = 12, fraction = 2) BigDecimal price,
                          @NotNull @Min(0) Integer quantity,
                          @NotNull ProductStatus status) { }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, String> createCategory(@Valid @RequestBody CategoryRequest request) {
        String id = UUID.randomUUID().toString();
        send(new CreateCategory(id, request.name(), request.description()));
        return Map.of("id", id);
    }

    @PutMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void updateCategory(@PathVariable UUID id, @Valid @RequestBody CategoryRequest request) {
        send(new UpdateCategory(id.toString(), request.name(), request.description()));
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, String> createProduct(@Valid @RequestBody ProductRequest request) {
        String id = UUID.randomUUID().toString();
        send(new CreateProduct(id, request.name(), request.categoryId().toString(), request.price(), request.quantity(), request.status()));
        return Map.of("id", id);
    }

    @PutMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void updateProduct(@PathVariable UUID id, @Valid @RequestBody ProductRequest request) {
        send(new UpdateProduct(id.toString(), request.name(), request.categoryId().toString(), request.price(), request.quantity(), request.status()));
    }

    @DeleteMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteProduct(@PathVariable UUID id) { send(new DeleteProduct(id.toString())); }

    private void send(Object command) {
        try {
            commands.sendAndWait(command);
        } catch (AggregateNotFoundException | IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource not found", e);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        }
    }
}
