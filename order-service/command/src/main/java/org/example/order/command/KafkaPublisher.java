package org.example.order.command;

import org.axonframework.config.EventProcessingConfigurer;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.PropagatingErrorHandler;
import org.example.order.common.OrderChangedEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
@ProcessingGroup("order-kafka")
class KafkaPublisher {
    private final KafkaTemplate<String, OrderChangedEvent> kafka;
    private final String topic;

    KafkaPublisher(KafkaTemplate<String, OrderChangedEvent> kafka,
                   @Value("${order.events.topic}") String topic,
                   EventProcessingConfigurer processors) {
        this.kafka = kafka;
        this.topic = topic;
        processors.registerListenerInvocationErrorHandler("order-kafka", config -> PropagatingErrorHandler.instance());
    }

    @EventHandler
    public void publish(OrderChangedEvent event) throws Exception {
        kafka.send(topic, event.id(), event).get(15, TimeUnit.SECONDS);
    }
}
