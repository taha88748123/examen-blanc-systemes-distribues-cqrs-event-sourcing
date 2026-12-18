package ma.enset.sd.examen.order.event.kafka;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Message Kafka publie sur le topic "order-events" a chaque creation de commande.
 * Il est consomme par le microservice analytics-service (Kafka Streams).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderCreatedEventMessage {
    private String orderId;
    private String customerId;
    private double totalAmount;
    private int totalQuantity;
    private String orderDate;
    private long timestamp;
}
