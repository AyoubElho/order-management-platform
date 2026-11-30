package org.example.inventory.command;

import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import org.example.inventory.common.InventoryChangedEvent;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;
import static org.example.inventory.common.InventoryChangedEvent.Type.CATEGORY;

@Aggregate
public class CategoryAggregate {
    @AggregateIdentifier
    private String id;
    private long revision;

    protected CategoryAggregate() { }

    @CommandHandler
    public CategoryAggregate(CreateCategory command) {
        apply(new InventoryChangedEvent(CATEGORY, command.id(), 0, false, command.name(), command.description(), null, null, null, null));
    }

    @CommandHandler
    public void handle(UpdateCategory command) {
        apply(new InventoryChangedEvent(CATEGORY, id, revision + 1, false, command.name(), command.description(), null, null, null, null));
    }

    @EventSourcingHandler
    public void on(InventoryChangedEvent event) {
        id = event.id();
        revision = event.revision();
    }
}
