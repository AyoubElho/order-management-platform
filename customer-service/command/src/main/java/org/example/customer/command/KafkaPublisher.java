package org.example.customer.command;

import org.axonframework.config.EventProcessingConfigurer;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.PropagatingErrorHandler;
import org.axonframework.config.ProcessingGroup;
import org.example.customer.common.CustomerChangedEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
@ProcessingGroup("customer-kafka")
class KafkaPublisher {
    private final KafkaTemplate<String, CustomerChangedEvent> kafka;
    private final String topic;

    KafkaPublisher(KafkaTemplate<String, CustomerChangedEvent> kafka,
                   @Value("${customer.events.topic}") String topic,
                   EventProcessingConfigurer processors) {
        this.kafka = kafka;
        this.topic = topic;
        processors.registerListenerInvocationErrorHandler("customer-kafka", config -> PropagatingErrorHandler.instance());
    }

    @EventHandler
    public void publish(CustomerChangedEvent event) throws Exception {
        kafka.send(topic, event.id(), event).get(15, TimeUnit.SECONDS);
    }
}
