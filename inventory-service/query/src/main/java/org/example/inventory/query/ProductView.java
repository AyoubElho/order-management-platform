package org.example.inventory.query;

import jakarta.persistence.*;
import org.example.inventory.common.InventoryChangedEvent;
import org.example.inventory.common.ProductStatus;

import java.math.BigDecimal;

@Entity
@Table(name = "products")
public class ProductView {
    @Id private String id;
    private long revision;
    private boolean deleted;
    private String name;
    private String categoryId;
    @Column(precision = 14, scale = 2) private BigDecimal price;
    private Integer quantity;
    @Enumerated(EnumType.STRING) private ProductStatus status;

    protected ProductView() { }
    ProductView(InventoryChangedEvent event) { update(event); }
    void update(InventoryChangedEvent event) {
        id = event.id();
        revision = event.revision();
        deleted = event.deleted();
        name = event.name();
        categoryId = event.categoryId();
        price = event.price();
        quantity = event.quantity();
        status = event.status();
    }
    public String getId() { return id; }
    public long getRevision() { return revision; }
    public boolean isDeleted() { return deleted; }
    public String getName() { return name; }
    public String getCategoryId() { return categoryId; }
    public BigDecimal getPrice() { return price; }
    public Integer getQuantity() { return quantity; }
    public ProductStatus getStatus() { return status; }
}
