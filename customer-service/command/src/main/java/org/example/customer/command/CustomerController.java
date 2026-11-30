package org.example.customer.command;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.modelling.command.AggregateNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/customers")
class CustomerController {
    private final CommandGateway commands;

    CustomerController(CommandGateway commands) { this.commands = commands; }

    record CustomerRequest(@NotBlank @Size(max = 255) String name,
                           @NotBlank @Size(max = 255) String address,
                           @NotBlank @Email @Size(max = 255) String email,
                           @NotBlank @Size(max = 30) String phone) { }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, String> create(@Valid @RequestBody CustomerRequest request) {
        String id = UUID.randomUUID().toString();
        commands.sendAndWait(new CreateCustomer(id, request.name(), request.address(), request.email(), request.phone()));
        return Map.of("id", id);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void update(@PathVariable UUID id, @Valid @RequestBody CustomerRequest request) {
        send(new UpdateCustomer(id.toString(), request.name(), request.address(), request.email(), request.phone()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID id) {
        send(new DeleteCustomer(id.toString()));
    }

    private void send(Object command) {
        try {
            commands.sendAndWait(command);
        } catch (AggregateNotFoundException | IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found", e);
        }
    }
}
