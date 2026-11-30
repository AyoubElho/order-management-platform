package org.example.inventory.query;

import org.example.inventory.common.InventoryChangedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.example.inventory.common.InventoryChangedEvent.Type.CATEGORY;
import static org.example.inventory.common.InventoryChangedEvent.Type.PRODUCT;
import static org.example.inventory.common.ProductStatus.DISPONIBLE;

@DataJpaTest
class InventoryProjectionTest {
    @Autowired CategoryRepository categories;
    @Autowired ProductRepository products;

    @Test
    void categoryUpdatesAndOlderProductEventsDoNotUndoDeletion() {
        var projection = new InventoryProjection(categories, products);
        var created = new InventoryChangedEvent(PRODUCT, "1", 0, false, "Laptop", null, "cat", BigDecimal.TEN, 2, DISPONIBLE);
        var deleted = new InventoryChangedEvent(PRODUCT, "1", 1, true, null, null, null, null, null, null);
        projection.on(new InventoryChangedEvent(CATEGORY, "cat", 0, false, "Computers", "Old", null, null, null, null));
        projection.on(new InventoryChangedEvent(CATEGORY, "cat", 1, false, "Computers", "New", null, null, null, null));
        projection.on(created);
        projection.on(deleted);
        projection.on(created);
        projection.on(deleted);
        assertThat(categories.findById("cat")).get().extracting(CategoryView::getDescription).isEqualTo("New");
        assertThat(products.findByIdAndDeletedFalse("1")).isEmpty();
        assertThat(products.findById("1")).get().extracting(ProductView::getRevision).isEqualTo(1L);
    }
}
