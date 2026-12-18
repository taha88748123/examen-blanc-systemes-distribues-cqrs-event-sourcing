package ma.enset.sd.examen.analytics.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.sd.examen.analytics.model.OrderAnalytics;
import ma.enset.sd.examen.analytics.service.AnalyticsStore;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consomme les resultats publies par la topologie Kafka Streams sur "order-analytics"
 * et les stocke / diffuse en temps reel.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OrderAnalyticsConsumer {

    private final AnalyticsStore analyticsStore;

    @KafkaListener(
            topics = "${app.kafka.order-analytics-topic:order-analytics}",
            groupId = "${spring.kafka.consumer.group-id:analytics-api-group}"
    )
    public void consume(OrderAnalytics analytics) {
        log.info("Analytics recu - fenetre [{}, {}] : count={}, totalAmount={}, totalQuantity={}",
                analytics.getWindowStart(), analytics.getWindowEnd(),
                analytics.getCount(), analytics.getTotalAmount(), analytics.getTotalQuantity());
        analyticsStore.add(analytics);
    }
}
