package org.example.analytics;

import org.apache.kafka.streams.KafkaStreams;
import org.apache.kafka.streams.StoreQueryParameters;
import org.apache.kafka.streams.errors.InvalidStateStoreException;
import org.apache.kafka.streams.state.QueryableStoreTypes;
import org.apache.kafka.streams.state.ReadOnlyWindowStore;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@RestController
class AnalyticsController {
    private final StreamsBuilderFactoryBean streams;
    AnalyticsController(StreamsBuilderFactoryBean streams) { this.streams = streams; }

    @GetMapping("/analytics/orders")
    List<OrderWindow> orders() {
        KafkaStreams kafkaStreams = streams.getKafkaStreams();
        if (kafkaStreams == null || kafkaStreams.state() != KafkaStreams.State.RUNNING) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Analytics is not ready");
        }
        try {
            ReadOnlyWindowStore<String, OrderTotals> store = kafkaStreams.store(
                    StoreQueryParameters.fromNameAndType(OrderAnalyticsTopology.WINDOW_STORE, QueryableStoreTypes.windowStore()));
            List<OrderWindow> result = new ArrayList<>();
            Instant now = Instant.now();
            try (var entries = store.fetch(OrderAnalyticsTopology.ALL_ORDERS, now.minus(OrderAnalyticsTopology.RETENTION), now)) {
                while (entries.hasNext()) {
                    var entry = entries.next();
                    Instant start = Instant.ofEpochMilli(entry.key);
                    result.add(new OrderWindow(start, start.plus(OrderAnalyticsTopology.WINDOW), entry.value.count(), entry.value.total()));
                }
            }
            return result;
        } catch (InvalidStateStoreException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Analytics state is not ready", e);
        }
    }
}
