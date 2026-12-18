package ma.enset.sd.examen.analytics.streams;

import ma.enset.sd.examen.analytics.model.OrderAnalytics;
import ma.enset.sd.examen.analytics.model.OrderAnalyticsAggregate;
import ma.enset.sd.examen.analytics.model.OrderCreatedEventMessage;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.Grouped;
import org.apache.kafka.streams.kstream.KStream;
import org.apache.kafka.streams.kstream.Materialized;
import org.apache.kafka.streams.kstream.Produced;
import org.apache.kafka.streams.kstream.TimeWindows;
import org.apache.kafka.streams.state.WindowStore;
import org.apache.kafka.common.utils.Bytes;
import org.springframework.kafka.support.serializer.JsonSerde;

import java.time.Duration;

/**
 * Topologie Kafka Streams :
 *
 *   topic "order-events"
 *        |  selectKey -> cle globale "GLOBAL"
 *        |  groupByKey
 *        |  windowedBy(TimeWindows.ofSizeWithNoGrace(5 secondes))   <-- fenetre temporelle fixe de 5s
 *        |  aggregate (count, totalAmount, totalQuantity)           <-- state store "order-analytics-store"
 *        |  map -> OrderAnalytics
 *        v
 *   topic "order-analytics"
 */
public class OrderAnalyticsTopology {

    public static final String ORDER_EVENTS_TOPIC = "order-events";
    public static final String ORDER_ANALYTICS_TOPIC = "order-analytics";
    public static final Duration WINDOW_SIZE = Duration.ofSeconds(5);
    public static final String STORE_NAME = "order-analytics-store";

    public KStream<String, OrderCreatedEventMessage> build(StreamsBuilder builder) {
        JsonSerde<OrderCreatedEventMessage> eventSerde = new JsonSerde<>(OrderCreatedEventMessage.class);
        JsonSerde<OrderAnalyticsAggregate> aggregateSerde = new JsonSerde<>(OrderAnalyticsAggregate.class);
        JsonSerde<OrderAnalytics> analyticsSerde = new JsonSerde<>(OrderAnalytics.class);

        KStream<String, OrderCreatedEventMessage> orders = builder.stream(
                ORDER_EVENTS_TOPIC, Consumed.with(Serdes.String(), eventSerde));

        orders
                .selectKey((key, event) -> "GLOBAL")
                .groupByKey(Grouped.with(Serdes.String(), eventSerde))
                .windowedBy(TimeWindows.ofSizeWithNoGrace(WINDOW_SIZE))
                .aggregate(
                        OrderAnalyticsAggregate::empty,
                        (key, event, aggregate) -> new OrderAnalyticsAggregate(
                                aggregate.getCount() + 1,
                                aggregate.getTotalAmount() + (event.getTotalAmount() == null ? 0.0 : event.getTotalAmount()),
                                aggregate.getTotalQuantity() + (event.getTotalQuantity() == null ? 0 : event.getTotalQuantity())),
                        Materialized.<String, OrderAnalyticsAggregate, WindowStore<Bytes, byte[]>>as(STORE_NAME)
                                .withKeySerde(Serdes.String())
                                .withValueSerde(aggregateSerde))
                .toStream()
                .map((windowedKey, aggregate) -> KeyValue.pair(
                        windowedKey.key(),
                        OrderAnalytics.builder()
                                .key(windowedKey.key())
                                .count(aggregate.getCount())
                                .totalAmount(Math.round(aggregate.getTotalAmount() * 100.0) / 100.0)
                                .totalQuantity(aggregate.getTotalQuantity())
                                .windowStart(windowedKey.window().start())
                                .windowEnd(windowedKey.window().end())
                                .computedAt(System.currentTimeMillis())
                                .build()))
                .to(ORDER_ANALYTICS_TOPIC, Produced.with(Serdes.String(), analyticsSerde));

        return orders;
    }
}
