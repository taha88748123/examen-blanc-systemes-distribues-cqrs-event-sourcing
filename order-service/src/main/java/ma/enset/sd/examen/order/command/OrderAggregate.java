package ma.enset.sd.examen.order.command;

import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.sd.examen.order.enums.OrderStatus;
import ma.enset.sd.examen.order.event.OrderCreatedEvent;
import ma.enset.sd.examen.order.event.OrderStatusUpdatedEvent;
import ma.enset.sd.examen.order.model.OrderLinePayload;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;

import java.util.List;

/**
 * Agregat Order (cote Command / Event Sourcing).
 * Regles metier :
 *  - une commande contient au moins une ligne, quantite > 0, 0 <= remise <= 100
 *  - le montant total est calcule dans l'agregat
 *  - les transitions de statut respectent le cycle de vie :
 *      CREE -> ACTIVEE | ABANDONNEE
 *      ACTIVEE -> EN_PREPARATION | ABANDONNEE
 *      EN_PREPARATION -> EXPEDIEE | ABANDONNEE
 *      EXPEDIEE -> LIVREE
 *      LIVREE et ABANDONNEE sont des etats terminaux
 */
@Aggregate
@NoArgsConstructor
@Slf4j
public class OrderAggregate {

    @AggregateIdentifier
    private String orderId;
    private String customerId;
    private String deliveryAddress;
    private String orderDate;
    private String deliveryDate;
    private OrderStatus status;
    private double totalAmount;
    private List<OrderLinePayload> lines;

    @CommandHandler
    public OrderAggregate(CreateOrderCommand command) {
        if (command.getCustomerId() == null || command.getCustomerId().isBlank()) {
            throw new IllegalArgumentException("Le client de la commande est obligatoire");
        }
        if (command.getDeliveryAddress() == null || command.getDeliveryAddress().isBlank()) {
            throw new IllegalArgumentException("L'adresse de livraison est obligatoire");
        }
        if (command.getLines() == null || command.getLines().isEmpty()) {
            throw new IllegalArgumentException("Une commande doit contenir au moins une ligne de commande");
        }
        double total = 0;
        for (OrderLinePayload line : command.getLines()) {
            if (line.getProductId() == null || line.getProductId().isBlank()) {
                throw new IllegalArgumentException("Le produit d'une ligne de commande est obligatoire");
            }
            if (line.getQuantity() <= 0) {
                throw new IllegalArgumentException("La quantite d'une ligne de commande doit etre strictement positive");
            }
            if (line.getUnitPrice() < 0) {
                throw new IllegalArgumentException("Le prix unitaire doit etre positif ou nul");
            }
            if (line.getDiscount() < 0 || line.getDiscount() > 100) {
                throw new IllegalArgumentException("La remise doit etre comprise entre 0 et 100 %");
            }
            total += line.getQuantity() * line.getUnitPrice() * (1 - line.getDiscount() / 100.0);
        }
        total = Math.round(total * 100.0) / 100.0;

        AggregateLifecycle.apply(OrderCreatedEvent.builder()
                .orderId(command.getOrderId())
                .customerId(command.getCustomerId())
                .deliveryAddress(command.getDeliveryAddress())
                .orderDate(command.getOrderDate())
                .deliveryDate(command.getDeliveryDate())
                .lines(command.getLines())
                .totalAmount(total)
                .build());
    }

    @CommandHandler
    public void handle(UpdateOrderStatusCommand command) {
        if (command.getNewStatus() == null) {
            throw new IllegalArgumentException("Le nouveau statut est obligatoire");
        }
        if (!isTransitionAllowed(this.status, command.getNewStatus())) {
            throw new IllegalStateException("Transition de statut invalide : " + this.status + " -> " + command.getNewStatus());
        }
        AggregateLifecycle.apply(OrderStatusUpdatedEvent.builder()
                .orderId(command.getOrderId())
                .newStatus(command.getNewStatus())
                .build());
    }

    private boolean isTransitionAllowed(OrderStatus current, OrderStatus target) {
        if (current == null || current == target) {
            return false;
        }
        return switch (current) {
            case CREE -> target == OrderStatus.ACTIVEE || target == OrderStatus.ABANDONNEE;
            case ACTIVEE -> target == OrderStatus.EN_PREPARATION || target == OrderStatus.ABANDONNEE;
            case EN_PREPARATION -> target == OrderStatus.EXPEDIEE || target == OrderStatus.ABANDONNEE;
            case EXPEDIEE -> target == OrderStatus.LIVREE;
            case LIVREE, ABANDONNEE -> false;
        };
    }

    @EventSourcingHandler
    public void on(OrderCreatedEvent event) {
        this.orderId = event.getOrderId();
        this.customerId = event.getCustomerId();
        this.deliveryAddress = event.getDeliveryAddress();
        this.orderDate = event.getOrderDate();
        this.deliveryDate = event.getDeliveryDate();
        this.lines = event.getLines();
        this.totalAmount = event.getTotalAmount();
        this.status = OrderStatus.CREE;
    }

    @EventSourcingHandler
    public void on(OrderStatusUpdatedEvent event) {
        this.status = event.getNewStatus();
    }
}
