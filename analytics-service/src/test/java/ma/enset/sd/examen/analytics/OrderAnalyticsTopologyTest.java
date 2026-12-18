package ma.enset.sd.examen.analytics;

import ma.enset.sd.examen.analytics.model.OrderAnalytics;
import ma.enset.sd.examen.analytics.model.OrderCreatedEventMessage;
import ma.enset.sd.examen.analytics.streams.OrderAnalyticsTopology;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.TestInputTopic;
import org.apache.kafka.streams.TestOutputTopic;
import org.apache.kafka.streams.TopologyTestDriver;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;

import java.time.Instant;
import java.util.List;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test unitaire de la topologie Kafka Streams avec TopologyTestDriver (aucun broker requis) :
 * verifie l'agregation du nombre de commandes et du montant total par fenetre de 5 secondes.
 */
class OrderAnalyticsTopologyTest {

    @Test
    void shouldCountOrdersAndSumAmountsPerFiveSecondWindows() {
        Properties props = new Properties();
        props.put(StreamsConfig.APPLICATION_ID_CONFIG, "order-analytics-test");
        props.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "dummy:9092");
        props.put(StreamsConfig.DEFAULT_KEY_SERDE_CLASS_CONFIG, Serdes.String().getClass().getName());
        props.put(StreamsConfig.DEFAULT_VALUE_SERDE_CLASS_CONFIG, org.springframework.kafka.support.serializer.JsonSerde.class.getName());

        StreamsBuilder builder = new StreamsBuilder();
        new OrderAnalyticsTopology().build(builder);

        // timestamp de base aligne sur une frontiere de fenetre de 5 secondes
        long t0 = 1_700_000_000_000L;

        try (TopologyTestDriver driver = new TopologyTestDriver(builder.build(), props)) {
            TestInputTopic<String, OrderCreatedEventMessage> inputTopic = driver.createInputTopic(
                    OrderAnalyticsTopology.ORDER_EVENTS_TOPIC,
                    new StringSerializer(),
                    new JsonSerializer<>());
            TestOutputTopic<String, OrderAnalytics> outputTopic = driver.createOutputTopic(
                    OrderAnalyticsTopology.ORDER_ANALYTICS_TOPIC,
                    new StringDeserializer(),
                    new JsonDeserializer<>(OrderAnalytics.class, false));

            // 2 commandes dans la premiere fenetre [t0, t0+5000)
            inputTopic.pipeInput("o1", new OrderCreatedEventMessage("o1", "c1", 100.0, 2, "2026-12-17", t0), Instant.ofEpochMilli(t0));
            inputTopic.pipeInput("o2", new OrderCreatedEventMessage("o2", "c2", 250.5, 3, "2026-12-17", t0 + 1000), Instant.ofEpochMilli(t0 + 1000));

            List<KeyValue<String, OrderAnalytics>> firstWindow = outputTopic.readKeyValuesToList();
            assertThat(firstWindow).isNotEmpty();
            OrderAnalytics window1 = firstWindow.get(firstWindow.size() - 1).value;
            assertThat(window1.getCount()).isEqualTo(2L);
            assertThat(window1.getTotalAmount()).isEqualTo(350.5);
            assertThat(window1.getTotalQuantity()).isEqualTo(5);
            assertThat(window1.getWindowStart()).isEqualTo(t0);
            assertThat(window1.getWindowEnd()).isEqualTo(t0 + 5000);
            assertThat(window1.getKey()).isEqualTo("GLOBAL");

            // 1 commande dans la fenetre suivante [t0+5000, t0+10000)
            inputTopic.pipeInput("o3", new OrderCreatedEventMessage("o3", "c1", 50.0, 1, "2026-12-17", t0 + 6000), Instant.ofEpochMilli(t0 + 6000));

            List<KeyValue<String, OrderAnalytics>> secondWindow = outputTopic.readKeyValuesToList();
            assertThat(secondWindow).isNotEmpty();
            OrderAnalytics window2 = secondWindow.get(secondWindow.size() - 1).value;
            assertThat(window2.getCount()).isEqualTo(1L);
            assertThat(window2.getTotalAmount()).isEqualTo(50.0);
            assertThat(window2.getWindowStart()).isEqualTo(t0 + 5000);
            assertThat(window2.getWindowEnd()).isEqualTo(t0 + 10000);
        }
    }
}
