package org.example.inventory.command;

import org.axonframework.test.aggregate.AggregateTestFixture;
import org.example.inventory.common.InventoryChangedEvent;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.example.inventory.common.InventoryChangedEvent.Type.PRODUCT;
import static org.example.inventory.common.ProductStatus.DISPONIBLE;
import static org.mockito.Mockito.*;

class InventoryAggregateTest {
    private final AggregateTestFixture<ProductAggregate> products = new AggregateTestFixture<>(ProductAggregate.class);
    private final CategoryVerifier categories = mock(CategoryVerifier.class);

    InventoryAggregateTest() { products.registerInjectableResource(categories); }

    @Test
    void productRequiresAnExistingCategory() {
        doThrow(new IllegalArgumentException("Category not found")).when(categories).requireCategory("missing");
        products.givenNoPriorActivity()
                .when(new CreateProduct("1", "Laptop", "missing", new BigDecimal("10.00"), 2, DISPONIBLE))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void productCanUseAnExistingCategory() {
        products.givenNoPriorActivity()
                .when(new CreateProduct("1", "Laptop", "cat", new BigDecimal("10.00"), 2, DISPONIBLE))
                .expectEvents(new InventoryChangedEvent(PRODUCT, "1", 0, false, "Laptop", null, "cat", new BigDecimal("10.00"), 2, DISPONIBLE));
    }

    @Test
    void deletedProductCannotBeChanged() {
        products.given(new InventoryChangedEvent(PRODUCT, "1", 0, false, "Laptop", null, "cat", BigDecimal.TEN, 2, DISPONIBLE),
                       new InventoryChangedEvent(PRODUCT, "1", 1, true, null, null, null, null, null, null))
                .when(new UpdateProduct("1", "Laptop", "cat", BigDecimal.TEN, 2, DISPONIBLE))
                .expectException(IllegalStateException.class);
    }
}
