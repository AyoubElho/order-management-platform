package org.example.inventory.query;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.example.inventory.common.InventoryChangedEvent;

@Entity
@Table(name = "categories")
public class CategoryView {
    @Id private String id;
    private long revision;
    private String name;
    private String description;

    protected CategoryView() { }
    CategoryView(InventoryChangedEvent event) { update(event); }
    void update(InventoryChangedEvent event) {
        id = event.id();
        revision = event.revision();
        name = event.name();
        description = event.description();
    }
    public String getId() { return id; }
    public long getRevision() { return revision; }
    public String getName() { return name; }
    public String getDescription() { return description; }
}
