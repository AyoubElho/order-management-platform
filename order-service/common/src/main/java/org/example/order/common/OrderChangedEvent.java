package org.example.order.common;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderChangedEvent(String id, long revision, String customerId, Instant orderDate,
                                Instant deliveryDate, String deliveryAddress, OrderStatus status,
                                List<OrderLine> lines, BigDecimal total) { }
