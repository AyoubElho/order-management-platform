package org.example.inventory.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;
import org.example.inventory.common.ProductStatus;

import java.math.BigDecimal;

record CreateCategory(@TargetAggregateIdentifier String id, String name, String description) { }
record UpdateCategory(@TargetAggregateIdentifier String id, String name, String description) { }
record CreateProduct(@TargetAggregateIdentifier String id, String name, String categoryId, BigDecimal price, int quantity, ProductStatus status) { }
record UpdateProduct(@TargetAggregateIdentifier String id, String name, String categoryId, BigDecimal price, int quantity, ProductStatus status) { }
record DeleteProduct(@TargetAggregateIdentifier String id) { }
