package ma.enset.sd.examen.order.event.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.sd.examen.order.event.OrderCreatedEvent;
import ma.enset.sd.examen.order.model.OrderLinePayload;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Publie chaque creation de commande sur le topic Kafka "order-events".
 * Groupe de traitement Axon dedie ("kafka-publisher") pour isoler la publication
 * des event handlers de projection.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ProcessingGroup("kafka-publisher")
public class OrderEventKafkaPublisher {

    private final KafkaTemplate<String, OrderCreatedEventMessage> kafkaTemplate;

    @Value("${app.kafka.order-events-topic:order-events}")
    private String orderEventsTopic;

    @EventHandler
    public void on(OrderCreatedEvent event) {
        int totalQuantity = event.getLines() == null ? 0 :
                event.getLines().stream().mapToInt(OrderLinePayload::getQuantity).sum();

        OrderCreatedEventMessage message = OrderCreatedEventMessage.builder()
                .orderId(event.getOrderId())
                .customerId(event.getCustomerId())
                .totalAmount(event.getTotalAmount())
                .totalQuantity(totalQuantity)
                .orderDate(event.getOrderDate())
                .timestamp(System.currentTimeMillis())
                .build();

        kafkaTemplate.send(orderEventsTopic, event.getOrderId(), message)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Echec de publication Kafka de la commande {}", event.getOrderId(), ex);
                    } else if (result != null) {
                        log.info("Commande {} publiee sur le topic '{}' (partition {}, offset {})",
                                event.getOrderId(), orderEventsTopic,
                                result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
                    }
                });
    }
}
