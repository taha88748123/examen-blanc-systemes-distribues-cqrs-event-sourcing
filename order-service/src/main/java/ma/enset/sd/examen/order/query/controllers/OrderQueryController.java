package ma.enset.sd.examen.order.query.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.sd.examen.order.client.CustomerClient;
import ma.enset.sd.examen.order.client.CustomerDTO;
import ma.enset.sd.examen.order.client.ProductClient;
import ma.enset.sd.examen.order.client.ProductDTO;
import ma.enset.sd.examen.order.exceptions.OrderNotFoundException;
import ma.enset.sd.examen.order.query.dtos.OrderLineResponseDTO;
import ma.enset.sd.examen.order.query.dtos.OrderResponseDTO;
import ma.enset.sd.examen.order.query.queries.GetAllOrdersQuery;
import ma.enset.sd.examen.order.query.queries.GetOrderByIdQuery;
import ma.enset.sd.examen.order.query.queries.GetOrdersByCustomerQuery;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controleur REST du cote Query. Les noms du client et des produits sont
 * enrichis via OpenFeign (avec tolerance aux pannes : noms null si indisponible).
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Orders - Query", description = "Consultation des commandes (Query Side)")
public class OrderQueryController {

    private final QueryGateway queryGateway;
    private final CustomerClient customerClient;
    private final ProductClient productClient;

    @GetMapping
    @Operation(summary = "Lister toutes les commandes")
    public List<OrderResponseDTO> getAllOrders() {
        List<OrderResponseDTO> orders = queryGateway.query(new GetAllOrdersQuery(),
                ResponseTypes.multipleInstancesOf(OrderResponseDTO.class)).join();
        orders.forEach(this::enrich);
        return orders;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une commande par son identifiant")
    public OrderResponseDTO getOrderById(@PathVariable String id) {
        OrderResponseDTO order = queryGateway.query(new GetOrderByIdQuery(id),
                ResponseTypes.instanceOf(OrderResponseDTO.class)).join();
        if (order == null) {
            throw new OrderNotFoundException(id);
        }
        return enrich(order);
    }

    @GetMapping("/by-customer/{customerId}")
    @Operation(summary = "Lister les commandes d'un client")
    public List<OrderResponseDTO> getOrdersByCustomer(@PathVariable String customerId) {
        List<OrderResponseDTO> orders = queryGateway.query(new GetOrdersByCustomerQuery(customerId),
                ResponseTypes.multipleInstancesOf(OrderResponseDTO.class)).join();
        orders.forEach(this::enrich);
        return orders;
    }

    private OrderResponseDTO enrich(OrderResponseDTO order) {
        try {
            CustomerDTO customer = customerClient.getCustomer(order.getCustomerId());
            if (customer != null) {
                order.setCustomerName(customer.getName());
            }
        } catch (Exception e) {
            log.warn("Enrichissement client impossible pour la commande {} : {}", order.getId(), e.getMessage());
        }
        if (order.getLines() != null) {
            for (OrderLineResponseDTO line : order.getLines()) {
                try {
                    ProductDTO product = productClient.getProduct(line.getProductId());
                    if (product != null) {
                        line.setProductName(product.getName());
                    }
                } catch (Exception e) {
                    log.warn("Enrichissement produit impossible pour la ligne {} : {}", line.getId(), e.getMessage());
                }
            }
        }
        return order;
    }
}
