package ma.enset.sd.examen.analytics.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Message consomme depuis le topic Kafka "order-events"
 * (publie par order-service a chaque creation de commande).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderCreatedEventMessage {
    private String orderId;
    private String customerId;
    private Double totalAmount;
    private Integer totalQuantity;
    private String orderDate;
    private Long timestamp;
}
