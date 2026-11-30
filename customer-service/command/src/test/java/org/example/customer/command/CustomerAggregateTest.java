package org.example.customer.command;

import org.axonframework.test.aggregate.AggregateTestFixture;
import org.example.customer.common.CustomerChangedEvent;
import org.junit.jupiter.api.Test;

class CustomerAggregateTest {
    private final AggregateTestFixture<CustomerAggregate> fixture = new AggregateTestFixture<>(CustomerAggregate.class);

    @Test
    void createProducesFirstEvent() {
        fixture.givenNoPriorActivity()
                .when(new CreateCustomer("1", "A", "Address", "a@example.com", "123"))
                .expectEvents(new CustomerChangedEvent("1", 0, false, "A", "Address", "a@example.com", "123"));
    }

    @Test
    void updateUsesReplayedRevision() {
        fixture.given(new CustomerChangedEvent("1", 0, false, "A", "Address", "a@example.com", "123"))
                .when(new UpdateCustomer("1", "B", "New address", "b@example.com", "456"))
                .expectEvents(new CustomerChangedEvent("1", 1, false, "B", "New address", "b@example.com", "456"));
    }

    @Test
    void deletedCustomerCannotBeChanged() {
        fixture.given(new CustomerChangedEvent("1", 0, false, "A", "Address", "a@example.com", "123"),
                      new CustomerChangedEvent("1", 1, true, null, null, null, null))
                .when(new UpdateCustomer("1", "B", "Address", "b@example.com", "456"))
                .expectException(IllegalStateException.class);
    }
}
