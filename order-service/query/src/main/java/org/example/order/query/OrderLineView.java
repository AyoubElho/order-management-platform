package org.example.order.query;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import org.example.order.common.OrderLine;

import java.math.BigDecimal;

@Embeddable
public class OrderLineView {
    private String id;
    private String productId;
    private int quantity;
    @Column(precision = 14, scale = 2) private BigDecimal unitPrice;
    @Column(precision = 5, scale = 2) private BigDecimal discount;

    protected OrderLineView() { }
    OrderLineView(OrderLine line) {
        id = line.id();
        productId = line.productId();
        quantity = line.quantity();
        unitPrice = line.unitPrice();
        discount = line.discount();
    }
    public String getId() { return id; }
    public String getProductId() { return productId; }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getDiscount() { return discount; }
}
