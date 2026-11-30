package org.example.inventory.command;

import org.axonframework.config.EventProcessingConfigurer;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.PropagatingErrorHandler;
import org.example.inventory.common.InventoryChangedEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
@ProcessingGroup("inventory-kafka")
class KafkaPublisher {
    private final KafkaTemplate<String, InventoryChangedEvent> kafka;
    private final String topic;

    KafkaPublisher(KafkaTemplate<String, InventoryChangedEvent> kafka,
                   @Value("${inventory.events.topic}") String topic,
                   EventProcessingConfigurer processors) {
        this.kafka = kafka;
        this.topic = topic;
        processors.registerListenerInvocationErrorHandler("inventory-kafka", config -> PropagatingErrorHandler.instance());
    }

    @EventHandler
    public void publish(InventoryChangedEvent event) throws Exception {
        kafka.send(topic, event.id(), event).get(15, TimeUnit.SECONDS);
    }
}
