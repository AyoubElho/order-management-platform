package org.example.customer.command;

import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import org.example.customer.common.CustomerChangedEvent;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class CustomerAggregate {
    @AggregateIdentifier
    private String id;
    private long revision;
    private boolean deleted;

    protected CustomerAggregate() { }

    @CommandHandler
    public CustomerAggregate(CreateCustomer command) {
        apply(new CustomerChangedEvent(command.id(), 0, false, command.name(), command.address(), command.email(), command.phone()));
    }

    @CommandHandler
    public void handle(UpdateCustomer command) {
        ensureActive();
        apply(new CustomerChangedEvent(id, revision + 1, false, command.name(), command.address(), command.email(), command.phone()));
    }

    @CommandHandler
    public void handle(DeleteCustomer command) {
        ensureActive();
        apply(new CustomerChangedEvent(id, revision + 1, true, null, null, null, null));
    }

    @EventSourcingHandler
    public void on(CustomerChangedEvent event) {
        id = event.id();
        revision = event.revision();
        deleted = event.deleted();
    }

    private void ensureActive() {
        if (deleted) throw new IllegalStateException("Customer has been deleted");
    }
}
