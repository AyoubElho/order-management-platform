package org.example.order.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;
import org.example.order.common.OrderLine;
import org.example.order.common.OrderStatus;

import java.time.Instant;
import java.util.List;

record CreateOrder(@TargetAggregateIdentifier String id, String customerId, Instant orderDate,
                   String deliveryAddress, List<OrderLine> lines) { }
record ChangeOrderStatus(@TargetAggregateIdentifier String id, OrderStatus status, Instant changedAt) { }
