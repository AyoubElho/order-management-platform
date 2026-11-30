package org.example.order.command;

import org.axonframework.test.aggregate.AggregateTestFixture;
import org.example.order.common.OrderChangedEvent;
import org.example.order.common.OrderLine;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.example.order.common.OrderStatus.*;

class OrderAggregateTest {
    private final AggregateTestFixture<OrderAggregate> fixture = new AggregateTestFixture<>(OrderAggregate.class);
    private final Instant date = Instant.parse("2026-01-01T10:00:00Z");
    private final List<OrderLine> lines = List.of(new OrderLine("line", "product", 2, new BigDecimal("199.99"), new BigDecimal("10")));
    private final OrderChangedEvent created = new OrderChangedEvent("1", 0, "customer", date, null, "Address", CREEE, lines, new BigDecimal("359.98"));

    @Test
    void createCalculatesDiscountedTotal() {
        fixture.givenNoPriorActivity()
                .when(new CreateOrder("1", "customer", date, "Address", lines))
                .expectEvents(created);
    }

    @Test
    void createdOrderCanBeActivated() {
        fixture.given(created)
                .when(new ChangeOrderStatus("1", ACTIVEE, date))
                .expectEvents(new OrderChangedEvent("1", 1, "customer", date, null, "Address", ACTIVEE, lines, new BigDecimal("359.98")));
    }

    @Test
    void orderCannotSkipToDelivered() {
        fixture.given(created)
                .when(new ChangeOrderStatus("1", LIVREE, date))
                .expectException(IllegalStateException.class);
    }

    @Test
    void deliveryRecordsDate() {
        Instant delivered = date.plusSeconds(100);
        fixture.given(new OrderChangedEvent("1", 3, "customer", date, null, "Address", EXPEDIEE, lines, new BigDecimal("359.98")))
                .when(new ChangeOrderStatus("1", LIVREE, delivered))
                .expectEvents(new OrderChangedEvent("1", 4, "customer", date, delivered, "Address", LIVREE, lines, new BigDecimal("359.98")));
    }
}
