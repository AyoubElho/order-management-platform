package org.example.analytics;

import com.fasterxml.jackson.databind.SerializationFeature;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.*;
import org.apache.kafka.streams.processor.api.FixedKeyProcessor;
import org.apache.kafka.streams.processor.api.FixedKeyProcessorContext;
import org.apache.kafka.streams.processor.api.FixedKeyRecord;
import org.apache.kafka.streams.state.KeyValueStore;
import org.apache.kafka.streams.state.Stores;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.support.serializer.JsonSerde;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.support.JacksonUtils;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

@Configuration
class OrderAnalyticsTopology {
    static final String WINDOW_STORE = "order-windows";
    static final String SEEN_STORE = "seen-order-ids";
    static final String ALL_ORDERS = "orders";
    static final Duration WINDOW = Duration.ofSeconds(5);
    static final Duration RETENTION = Duration.ofHours(24);

    @Bean
    NewTopic orderEventsTopic(@Value("${analytics.input-topic}") String topic) {
        return TopicBuilder.name(topic).partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic analyticsResultsTopic(@Value("${analytics.output-topic}") String topic) {
        return TopicBuilder.name(topic).partitions(1).replicas(1).build();
    }

    @Bean
    KStream<String, OrderEvent> orderAnalytics(StreamsBuilder builder,
            @Value("${analytics.input-topic}") String input,
            @Value("${analytics.output-topic}") String output) {
        var events = new JsonSerde<>(OrderEvent.class).ignoreTypeHeaders();
        var totals = new JsonSerde<>(OrderTotals.class).ignoreTypeHeaders();
        var windows = new JsonSerde<>(OrderWindow.class,
                JacksonUtils.enhancedObjectMapper().disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)).ignoreTypeHeaders();

        builder.addStateStore(Stores.keyValueStoreBuilder(Stores.persistentKeyValueStore(SEEN_STORE),
                Serdes.String(), Serdes.Long()));

        KStream<String, OrderEvent> activated = builder.stream(input, Consumed.with(Serdes.String(), events))
                .filter((key, event) -> event != null && "ACTIVEE".equals(event.status()))
                .processValues(() -> new FixedKeyProcessor<String, OrderEvent, OrderEvent>() {
                    private FixedKeyProcessorContext<String, OrderEvent> context;
                    private KeyValueStore<String, Long> seen;

                    @Override
                    public void init(FixedKeyProcessorContext<String, OrderEvent> context) {
                        this.context = context;
                        this.seen = context.getStateStore(SEEN_STORE);
                    }

                    @Override
                    public void process(FixedKeyRecord<String, OrderEvent> record) {
                        OrderEvent event = record.value();
                        if (record.key() == null || !record.key().equals(event.id()) || event.total() == null || event.total().signum() < 0) {
                            throw new IllegalArgumentException("Invalid activated order event");
                        }
                        if (seen.get(record.key()) == null) {
                            // shortcut: seen order IDs grow indefinitely, introduce durable bounded deduplication when scaling.
                            seen.put(record.key(), record.timestamp());
                            context.forward(record);
                        }
                    }
                }, SEEN_STORE);

        activated.groupBy((key, event) -> ALL_ORDERS, Grouped.with(Serdes.String(), events))
                .windowedBy(TimeWindows.ofSizeAndGrace(WINDOW, Duration.ofSeconds(5)))
                .aggregate(() -> new OrderTotals(0, BigDecimal.ZERO),
                        (key, event, current) -> new OrderTotals(current.count() + 1, current.total().add(event.total())),
                        Materialized.<String, OrderTotals, org.apache.kafka.streams.state.WindowStore<org.apache.kafka.common.utils.Bytes, byte[]>>as(WINDOW_STORE)
                                .withKeySerde(Serdes.String()).withValueSerde(totals).withRetention(RETENTION))
                .toStream()
                .map((window, total) -> KeyValue.pair(Long.toString(window.window().start()),
                        new OrderWindow(Instant.ofEpochMilli(window.window().start()),
                                Instant.ofEpochMilli(window.window().end()), total.count(), total.total())))
                .to(output, Produced.with(Serdes.String(), windows));
        return activated;
    }
}
