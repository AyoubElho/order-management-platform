package org.example.customer.query;

import org.example.customer.common.CustomerChangedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class CustomerProjectionTest {
    @Autowired CustomerRepository customers;

    @Test
    void duplicateAndOlderEventsDoNotUndoDeletion() {
        CustomerProjection projection = new CustomerProjection(customers);
        var created = new CustomerChangedEvent("1", 0, false, "A", "Address", "a@example.com", "123");
        var deleted = new CustomerChangedEvent("1", 1, true, null, null, null, null);
        projection.on(created);
        projection.on(deleted);
        projection.on(created);
        projection.on(deleted);
        assertThat(customers.findByIdAndDeletedFalse("1")).isEmpty();
        assertThat(customers.findById("1")).get().extracting(CustomerView::getRevision).isEqualTo(1L);
    }
}
