package ma.enset.sd.examen.order.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.enset.sd.examen.order.model.OrderLinePayload;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderCreatedEvent {
    private String orderId;
    private String customerId;
    private String deliveryAddress;
    private String orderDate;
    private String deliveryDate;
    private List<OrderLinePayload> lines;
    private double totalAmount;
}
