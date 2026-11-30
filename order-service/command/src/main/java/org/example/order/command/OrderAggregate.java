package org.example.order.command;

import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import org.example.order.common.OrderChangedEvent;
import org.example.order.common.OrderLine;
import org.example.order.common.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;
import static org.example.order.common.OrderStatus.*;

@Aggregate
public class OrderAggregate {
    @AggregateIdentifier private String id;
    private long revision;
    private String customerId;
    private Instant orderDate;
    private String deliveryAddress;
    private OrderStatus status;
    private List<OrderLine> lines;
    private BigDecimal total;

    protected OrderAggregate() { }

    @CommandHandler
    public OrderAggregate(CreateOrder command) {
        BigDecimal total = command.lines().stream().map(OrderLine::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        apply(new OrderChangedEvent(command.id(), 0, command.customerId(), command.orderDate(), null,
                command.deliveryAddress(), CREEE, List.copyOf(command.lines()), total));
    }

    @CommandHandler
    public void handle(ChangeOrderStatus command) {
        boolean allowed = switch (status) {
            case CREEE -> command.status() == ACTIVEE || command.status() == ABANDONNEE;
            case ACTIVEE -> command.status() == EN_PREPARATION || command.status() == ABANDONNEE;
            case EN_PREPARATION -> command.status() == EXPEDIEE || command.status() == ABANDONNEE;
            case EXPEDIEE -> command.status() == LIVREE;
            case ABANDONNEE, LIVREE -> false;
        };
        if (!allowed) throw new IllegalStateException("Invalid order status transition");
        apply(new OrderChangedEvent(id, revision + 1, customerId, orderDate,
                command.status() == LIVREE ? command.changedAt() : null,
                deliveryAddress, command.status(), lines, total));
    }

    @EventSourcingHandler
    public void on(OrderChangedEvent event) {
        id = event.id();
        revision = event.revision();
        customerId = event.customerId();
        orderDate = event.orderDate();
        deliveryAddress = event.deliveryAddress();
        status = event.status();
        lines = event.lines();
        total = event.total();
    }
}
