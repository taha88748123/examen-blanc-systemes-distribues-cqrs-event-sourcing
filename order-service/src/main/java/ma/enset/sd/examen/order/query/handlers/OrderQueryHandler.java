package ma.enset.sd.examen.order.query.handlers;

import lombok.RequiredArgsConstructor;
import ma.enset.sd.examen.order.query.dtos.OrderLineResponseDTO;
import ma.enset.sd.examen.order.query.dtos.OrderResponseDTO;
import ma.enset.sd.examen.order.query.entities.Order;
import ma.enset.sd.examen.order.query.entities.OrderLine;
import ma.enset.sd.examen.order.query.queries.GetAllOrdersQuery;
import ma.enset.sd.examen.order.query.queries.GetOrderByIdQuery;
import ma.enset.sd.examen.order.query.queries.GetOrdersByCustomerQuery;
import ma.enset.sd.examen.order.query.repositories.OrderRepository;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
public class OrderQueryHandler {

    private final OrderRepository orderRepository;

    @QueryHandler
    @Transactional(readOnly = true)
    public List<OrderResponseDTO> handle(GetAllOrdersQuery query) {
        return orderRepository.findAll().stream().map(this::toDTO).toList();
    }

    @QueryHandler
    @Transactional(readOnly = true)
    public OrderResponseDTO handle(GetOrderByIdQuery query) {
        return orderRepository.findById(query.orderId()).map(this::toDTO).orElse(null);
    }

    @QueryHandler
    @Transactional(readOnly = true)
    public List<OrderResponseDTO> handle(GetOrdersByCustomerQuery query) {
        return orderRepository.findByCustomerId(query.customerId()).stream().map(this::toDTO).toList();
    }

    private OrderResponseDTO toDTO(Order order) {
        return OrderResponseDTO.builder()
                .id(order.getId())
                .customerId(order.getCustomerId())
                .deliveryAddress(order.getDeliveryAddress())
                .orderDate(order.getOrderDate())
                .deliveryDate(order.getDeliveryDate())
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .lines(order.getLines() == null ? List.of() : order.getLines().stream().map(this::toLineDTO).toList())
                .build();
    }

    private OrderLineResponseDTO toLineDTO(OrderLine line) {
        double lineTotal = Math.round(line.getQuantity() * line.getUnitPrice() * (1 - line.getDiscount() / 100.0) * 100.0) / 100.0;
        return OrderLineResponseDTO.builder()
                .id(line.getId())
                .productId(line.getProductId())
                .quantity(line.getQuantity())
                .unitPrice(line.getUnitPrice())
                .discount(line.getDiscount())
                .lineTotal(lineTotal)
                .build();
    }
}
