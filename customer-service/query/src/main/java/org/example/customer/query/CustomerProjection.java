package org.example.customer.query;

import org.example.customer.common.CustomerChangedEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class CustomerProjection {
    private final CustomerRepository customers;

    CustomerProjection(CustomerRepository customers) { this.customers = customers; }

    @KafkaListener(topics = "${customer.events.topic}")
    @Transactional
    public void on(CustomerChangedEvent event) {
        CustomerView current = customers.findById(event.id()).orElse(null);
        if (current == null) {
            customers.save(new CustomerView(event));
        } else if (event.revision() > current.getRevision()) {
            current.update(event);
        }
    }
}
