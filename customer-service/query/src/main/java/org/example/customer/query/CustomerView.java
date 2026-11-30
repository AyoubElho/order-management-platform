package org.example.customer.query;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.example.customer.common.CustomerChangedEvent;

@Entity
@Table(name = "customers")
public class CustomerView {
    @Id
    private String id;
    private long revision;
    private boolean deleted;
    private String name;
    private String address;
    private String email;
    private String phone;

    protected CustomerView() { }

    CustomerView(CustomerChangedEvent event) { update(event); }

    void update(CustomerChangedEvent event) {
        id = event.id();
        revision = event.revision();
        deleted = event.deleted();
        name = event.name();
        address = event.address();
        email = event.email();
        phone = event.phone();
    }

    public String getId() { return id; }
    public long getRevision() { return revision; }
    public boolean isDeleted() { return deleted; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
}
