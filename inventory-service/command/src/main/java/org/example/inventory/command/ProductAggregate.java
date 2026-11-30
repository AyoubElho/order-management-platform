package org.example.inventory.command;

import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import org.example.inventory.common.InventoryChangedEvent;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;
import static org.example.inventory.common.InventoryChangedEvent.Type.PRODUCT;

@Aggregate
public class ProductAggregate {
    @AggregateIdentifier
    private String id;
    private long revision;
    private boolean deleted;

    protected ProductAggregate() { }

    @CommandHandler
    public ProductAggregate(CreateProduct command, CategoryVerifier categories) {
        categories.requireCategory(command.categoryId());
        apply(new InventoryChangedEvent(PRODUCT, command.id(), 0, false, command.name(), null, command.categoryId(), command.price(), command.quantity(), command.status()));
    }

    @CommandHandler
    public void handle(UpdateProduct command, CategoryVerifier categories) {
        ensureActive();
        categories.requireCategory(command.categoryId());
        apply(new InventoryChangedEvent(PRODUCT, id, revision + 1, false, command.name(), null, command.categoryId(), command.price(), command.quantity(), command.status()));
    }

    @CommandHandler
    public void handle(DeleteProduct command) {
        ensureActive();
        apply(new InventoryChangedEvent(PRODUCT, id, revision + 1, true, null, null, null, null, null, null));
    }

    @EventSourcingHandler
    public void on(InventoryChangedEvent event) {
        id = event.id();
        revision = event.revision();
        deleted = event.deleted();
    }

    private void ensureActive() {
        if (deleted) throw new IllegalStateException("Product has been deleted");
    }

}
