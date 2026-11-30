package org.example.order.query;

import jakarta.persistence.*;
import org.example.order.common.OrderChangedEvent;
import org.example.order.common.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class OrderView {
    @Id private String id;
    private long revision;
    private String customerId;
    private Instant orderDate;
    private Instant deliveryDate;
    private String deliveryAddress;
    @Enumerated(EnumType.STRING) private OrderStatus status;
    @Column(precision = 22, scale = 2) private BigDecimal total;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "order_lines", joinColumns = @JoinColumn(name = "order_id"))
    @OrderColumn(name = "line_index")
    private List<OrderLineView> lines = new ArrayList<>();

    protected OrderView() { }
    OrderView(OrderChangedEvent event) { update(event); }
    void update(OrderChangedEvent event) {
        id = event.id();
        revision = event.revision();
        customerId = event.customerId();
        orderDate = event.orderDate();
        deliveryDate = event.deliveryDate();
        deliveryAddress = event.deliveryAddress();
        status = event.status();
        total = event.total();
        lines.clear();
        event.lines().forEach(line -> lines.add(new OrderLineView(line)));
    }
    public String getId() { return id; }
    public long getRevision() { return revision; }
    public String getCustomerId() { return customerId; }
    public Instant getOrderDate() { return orderDate; }
    public Instant getDeliveryDate() { return deliveryDate; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public OrderStatus getStatus() { return status; }
    public BigDecimal getTotal() { return total; }
    public List<OrderLineView> getLines() { return lines; }
}
