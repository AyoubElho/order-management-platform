package org.example.inventory.common;

import java.math.BigDecimal;

public record InventoryChangedEvent(Type type, String id, long revision, boolean deleted,
                                    String name, String description, String categoryId,
                                    BigDecimal price, Integer quantity, ProductStatus status) {
    public enum Type { CATEGORY, PRODUCT }
}
