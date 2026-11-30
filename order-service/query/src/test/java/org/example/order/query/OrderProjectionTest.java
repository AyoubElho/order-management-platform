package org.example.order.query;

import org.example.order.common.OrderChangedEvent;
import org.example.order.common.OrderLine;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.example.order.common.OrderStatus.*;

@DataJpaTest
class OrderProjectionTest {
    @Autowired OrderRepository orders;

    @Test
    void repeatedOldEventsCannotUndoStatusAndLines() {
        var date = Instant.parse("2026-01-01T10:00:00Z");
        var lines = List.of(new OrderLine("line", "product", 2, new BigDecimal("20.00"), new BigDecimal("10")));
        var created = new OrderChangedEvent("1", 0, "customer", date, null, "Address", CREEE, lines, new BigDecimal("36.00"));
        var active = new OrderChangedEvent("1", 1, "customer", date, null, "Address", ACTIVEE, lines, new BigDecimal("36.00"));
        var projection = new OrderProjection(orders);
        projection.on(created);
        projection.on(active);
        projection.on(created);
        projection.on(active);
        OrderView result = orders.findById("1").orElseThrow();
        assertThat(result.getStatus()).isEqualTo(ACTIVEE);
        assertThat(result.getRevision()).isEqualTo(1);
        assertThat(result.getLines()).hasSize(1);
        assertThat(result.getLines().getFirst().getProductId()).isEqualTo("product");
    }
}
