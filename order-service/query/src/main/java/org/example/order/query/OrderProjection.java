package org.example.order.query;

import org.example.order.common.OrderChangedEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class OrderProjection {
    private final OrderRepository orders;
    OrderProjection(OrderRepository orders) { this.orders = orders; }

    @KafkaListener(topics = "${order.events.topic}")
    @Transactional
    public void on(OrderChangedEvent event) {
        OrderView current = orders.findById(event.id()).orElse(null);
        if (current == null) orders.save(new OrderView(event));
        else if (event.revision() > current.getRevision()) current.update(event);
    }
}
