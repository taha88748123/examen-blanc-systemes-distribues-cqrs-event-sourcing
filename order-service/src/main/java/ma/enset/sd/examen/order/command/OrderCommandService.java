package ma.enset.sd.examen.order.command;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.sd.examen.order.client.CustomerClient;
import ma.enset.sd.examen.order.client.CustomerDTO;
import ma.enset.sd.examen.order.client.ProductClient;
import ma.enset.sd.examen.order.client.ProductDTO;
import ma.enset.sd.examen.order.enums.OrderStatus;
import ma.enset.sd.examen.order.exceptions.InvalidOrderException;
import ma.enset.sd.examen.order.model.OrderLinePayload;
import ma.enset.sd.examen.order.query.dtos.OrderLineResponseDTO;
import ma.enset.sd.examen.order.query.dtos.OrderResponseDTO;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Service applicatif du cote Command :
 *  1. Valide le client via OpenFeign (customer-service)
 *  2. Valide chaque produit via OpenFeign (inventory-service) : existence, etat, stock, prix unitaire
 *  3. Construit et envoie la CreateOrderCommand sur le Command Bus Axon
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OrderCommandService {

    private final CommandGateway commandGateway;
    private final CustomerClient customerClient;
    private final ProductClient productClient;

    public OrderResponseDTO createOrder(CreateOrderRequestDTO request) {
        CustomerDTO customer = fetchCustomer(request.getCustomerId());

        List<OrderLinePayload> payloads = new ArrayList<>();
        List<OrderLineResponseDTO> lineDTOs = new ArrayList<>();
        for (OrderLineRequestDTO line : request.getLines()) {
            ProductDTO product = fetchProduct(line.getProductId());
            if ("RUPTURE".equalsIgnoreCase(product.getState()) || "ABANDON".equalsIgnoreCase(product.getState())) {
                throw new InvalidOrderException("Le produit '" + product.getName() + "' n'est pas commandable (etat : " + product.getState() + ")");
            }
            if (product.getStockQuantity() < line.getQuantity()) {
                throw new InvalidOrderException("Stock insuffisant pour le produit '" + product.getName()
                        + "' (demande : " + line.getQuantity() + ", disponible : " + product.getStockQuantity() + ")");
            }
            double discount = line.getDiscount() == null ? 0.0 : line.getDiscount();
            payloads.add(OrderLinePayload.builder()
                    .productId(product.getId())
                    .quantity(line.getQuantity())
                    .unitPrice(product.getPrice())
                    .discount(discount)
                    .build());
            double lineTotal = Math.round(line.getQuantity() * product.getPrice() * (1 - discount / 100.0) * 100.0) / 100.0;
            lineDTOs.add(OrderLineResponseDTO.builder()
                    .productId(product.getId())
                    .productName(product.getName())
                    .quantity(line.getQuantity())
                    .unitPrice(product.getPrice())
                    .discount(discount)
                    .lineTotal(lineTotal)
                    .build());
        }

        String orderId = UUID.randomUUID().toString();
        String orderDate = LocalDate.now().toString();
        String deliveryDate = (request.getDeliveryDate() != null ? request.getDeliveryDate() : LocalDate.now().plusDays(3)).toString();

        commandGateway.sendAndWait(CreateOrderCommand.builder()
                .orderId(orderId)
                .customerId(request.getCustomerId())
                .deliveryAddress(request.getDeliveryAddress())
                .orderDate(orderDate)
                .deliveryDate(deliveryDate)
                .lines(payloads)
                .build());

        double totalAmount = lineDTOs.stream().mapToDouble(OrderLineResponseDTO::getLineTotal).sum();
        totalAmount = Math.round(totalAmount * 100.0) / 100.0;

        return OrderResponseDTO.builder()
                .id(orderId)
                .customerId(request.getCustomerId())
                .customerName(customer.getName())
                .deliveryAddress(request.getDeliveryAddress())
                .orderDate(LocalDate.parse(orderDate))
                .deliveryDate(LocalDate.parse(deliveryDate))
                .status(OrderStatus.CREE)
                .totalAmount(totalAmount)
                .lines(lineDTOs)
                .build();
    }

    public OrderResponseDTO updateOrderStatus(String orderId, OrderStatus newStatus) {
        commandGateway.sendAndWait(UpdateOrderStatusCommand.builder()
                .orderId(orderId)
                .newStatus(newStatus)
                .build());
        return OrderResponseDTO.builder()
                .id(orderId)
                .status(newStatus)
                .build();
    }

    private CustomerDTO fetchCustomer(String customerId) {
        try {
            CustomerDTO customer = customerClient.getCustomer(customerId);
            if (customer == null) {
                throw new InvalidOrderException("Client introuvable : " + customerId);
            }
            return customer;
        } catch (FeignException e) {
            if (e.status() == 404) {
                throw new InvalidOrderException("Client introuvable : " + customerId);
            }
            throw new InvalidOrderException("Impossible de joindre customer-service (HTTP " + e.status() + ")");
        }
    }

    private ProductDTO fetchProduct(String productId) {
        try {
            ProductDTO product = productClient.getProduct(productId);
            if (product == null) {
                throw new InvalidOrderException("Produit introuvable : " + productId);
            }
            return product;
        } catch (FeignException e) {
            if (e.status() == 404) {
                throw new InvalidOrderException("Produit introuvable : " + productId);
            }
            throw new InvalidOrderException("Impossible de joindre inventory-service (HTTP " + e.status() + ")");
        }
    }
}
