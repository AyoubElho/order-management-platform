package org.example.inventory.query;

import org.example.inventory.common.InventoryChangedEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class InventoryProjection {
    private final CategoryRepository categories;
    private final ProductRepository products;

    InventoryProjection(CategoryRepository categories, ProductRepository products) {
        this.categories = categories;
        this.products = products;
    }

    @KafkaListener(topics = "${inventory.events.topic}")
    @Transactional
    public void on(InventoryChangedEvent event) {
        switch (event.type()) {
            case CATEGORY -> {
                CategoryView current = categories.findById(event.id()).orElse(null);
                if (current == null) categories.save(new CategoryView(event));
                else if (event.revision() > current.getRevision()) current.update(event);
            }
            case PRODUCT -> {
                ProductView current = products.findById(event.id()).orElse(null);
                if (current == null) products.save(new ProductView(event));
                else if (event.revision() > current.getRevision()) current.update(event);
            }
        }
    }
}
