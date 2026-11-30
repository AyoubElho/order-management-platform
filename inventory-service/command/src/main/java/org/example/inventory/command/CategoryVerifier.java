package org.example.inventory.command;

import org.axonframework.eventsourcing.eventstore.EventStore;
import org.axonframework.modelling.command.AggregateNotFoundException;
import org.example.inventory.common.InventoryChangedEvent;
import org.springframework.stereotype.Component;

import static org.example.inventory.common.InventoryChangedEvent.Type.CATEGORY;

@Component
class CategoryVerifier {
    private final EventStore store;

    CategoryVerifier(EventStore store) { this.store = store; }

    void requireCategory(String categoryId) {
        try {
            var events = store.readEvents(categoryId);
            if (events.hasNext() && events.peek().getPayload() instanceof InventoryChangedEvent event && event.type() == CATEGORY) return;
        } catch (AggregateNotFoundException ignored) {
            // Some event store implementations report an absent stream as an exception.
        }
        throw new IllegalArgumentException("Category not found");
    }
}
