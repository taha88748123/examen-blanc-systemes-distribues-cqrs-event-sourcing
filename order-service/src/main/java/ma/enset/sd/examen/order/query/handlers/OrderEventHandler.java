package ma.enset.sd.examen.order.query.handlers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.sd.examen.order.enums.OrderStatus;
import ma.enset.sd.examen.order.event.OrderCreatedEvent;
import ma.enset.sd.examen.order.event.OrderStatusUpdatedEvent;
import ma.enset.sd.examen.order.model.OrderLinePayload;
import ma.enset.sd.examen.order.query.entities.Order;
import ma.enset.sd.examen.order.query.entities.OrderLine;
import ma.enset.sd.examen.order.query.repositories.OrderRepository;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Projette les evenements Order dans la base relationnelle de lecture.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventHandler {

    private final OrderRepository orderRepository;

    @EventHandler
    public void on(OrderCreatedEvent event) {
        log.info("Projection OrderCreatedEvent {} (montant = {})", event.getOrderId(), event.getTotalAmount());
        Order order = Order.builder()
                .id(event.getOrderId())
                .customerId(event.getCustomerId())
                .deliveryAddress(event.getDeliveryAddress())
                .orderDate(LocalDate.parse(event.getOrderDate()))
                .deliveryDate(LocalDate.parse(event.getDeliveryDate()))
                .status(OrderStatus.CREE)
                .totalAmount(event.getTotalAmount())
                .lines(new ArrayList<>())
                .build();
        List<OrderLine> lines = new ArrayList<>();
        for (OrderLinePayload payload : event.getLines()) {
            lines.add(OrderLine.builder()
                    .productId(payload.getProductId())
                    .quantity(payload.getQuantity())
                    .unitPrice(payload.getUnitPrice())
                    .discount(payload.getDiscount())
                    .order(order)
                    .build());
        }
        order.setLines(lines);
        orderRepository.save(order);
    }

    @EventHandler
    public void on(OrderStatusUpdatedEvent event) {
        log.info("Projection OrderStatusUpdatedEvent {} -> {}", event.getOrderId(), event.getNewStatus());
        orderRepository.findById(event.getOrderId()).ifPresent(order -> {
            order.setStatus(event.getNewStatus());
            orderRepository.save(order);
        });
    }
}
