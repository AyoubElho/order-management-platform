package org.example.analytics;

import org.apache.kafka.common.header.internals.RecordHeaders;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.*;
import org.apache.kafka.streams.test.TestRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.kafka.support.serializer.JsonSerde;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

class OrderAnalyticsTopologyTest {
    @TempDir Path stateDirectory;
    private TopologyTestDriver driver;
    private TestInputTopic<String, String> input;
    private TestOutputTopic<String, OrderWindow> output;

    @BeforeEach
    void setup() {
        StreamsBuilder builder = new StreamsBuilder();
        new OrderAnalyticsTopology().orderAnalytics(builder, "orders", "totals");
        Properties properties = new Properties();
        properties.put(StreamsConfig.APPLICATION_ID_CONFIG, "analytics-test");
        properties.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092");
        properties.put(StreamsConfig.STATE_DIR_CONFIG, stateDirectory.toString());
        properties.put(StreamsConfig.STATESTORE_CACHE_MAX_BYTES_CONFIG, 0);
        driver = new TopologyTestDriver(builder.build(), properties);
        input = driver.createInputTopic("orders", Serdes.String().serializer(), Serdes.String().serializer());
        output = driver.createOutputTopic("totals", Serdes.String().deserializer(),
                new JsonSerde<>(OrderWindow.class).ignoreTypeHeaders().deserializer());
    }

    @AfterEach
    void close() { driver.close(); }

    @Test
    void countsActivatedOrdersOnceInFiveSecondWindows() {
        send("a", "CREEE", "100.00", 1000);
        assertThat(output.isEmpty()).isTrue();
        send("a", "ACTIVEE", "10.10", 1000);
        var first = output.readValue();
        assertThat(first.start()).isEqualTo(Instant.ofEpochMilli(0));
        assertThat(first.end()).isEqualTo(Instant.ofEpochMilli(5000));
        assertThat(first.count()).isEqualTo(1);
        assertThat(first.total()).isEqualByComparingTo("10.10");

        send("b", "ACTIVEE", "30.10", 4000);
        var second = output.readValue();
        assertThat(second.count()).isEqualTo(2);
        assertThat(second.total()).isEqualByComparingTo("40.20");
        send("a", "ACTIVEE", "10.10", 4500);
        assertThat(output.isEmpty()).isTrue();

        send("c", "ACTIVEE", "5.00", 5000);
        var next = output.readValue();
        assertThat(next.start()).isEqualTo(Instant.ofEpochMilli(5000));
        assertThat(next.count()).isEqualTo(1);
        assertThat(next.total()).isEqualByComparingTo("5.00");
    }

    @Test
    void acceptsRecordsDuringGracePeriodAndDropsLaterOnes() {
        send("a", "ACTIVEE", "1.00", 1000);
        output.readValue();
        send("b", "ACTIVEE", "2.00", 6000);
        output.readValue();
        send("c", "ACTIVEE", "3.00", 2000);
        assertThat(output.readValue().total()).isEqualByComparingTo("4.00");
        send("d", "ACTIVEE", "4.00", 11000);
        output.readValue();
        send("e", "ACTIVEE", "5.00", 3000);
        assertThat(output.isEmpty()).isTrue();
    }

    private void send(String id, String status, String amount, long timestamp) {
        String json = "{\"id\":\"" + id + "\",\"status\":\"" + status + "\",\"total\":" + amount + ",\"revision\":1}";
        var headers = new RecordHeaders().add("__TypeId__", "org.example.order.common.OrderChangedEvent".getBytes(StandardCharsets.UTF_8));
        input.pipeInput(new TestRecord<>(id, json, headers, Instant.ofEpochMilli(timestamp)));
    }
}
