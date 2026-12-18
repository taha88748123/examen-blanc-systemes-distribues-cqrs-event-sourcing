package ma.enset.sd.examen.order;

import ma.enset.sd.examen.order.command.CreateOrderCommand;
import ma.enset.sd.examen.order.command.OrderAggregate;
import ma.enset.sd.examen.order.command.UpdateOrderStatusCommand;
import ma.enset.sd.examen.order.enums.OrderStatus;
import ma.enset.sd.examen.order.event.OrderCreatedEvent;
import ma.enset.sd.examen.order.event.OrderStatusUpdatedEvent;
import ma.enset.sd.examen.order.model.OrderLinePayload;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

class OrderAggregateTest {

    private FixtureConfiguration<OrderAggregate> fixture;

    private static final List<OrderLinePayload> LINES = List.of(
            OrderLinePayload.builder().productId("p1").quantity(2).unitPrice(100.0).discount(10.0).build(), // 180.0
            OrderLinePayload.builder().productId("p2").quantity(1).unitPrice(50.0).discount(0.0).build()    // 50.0
    );

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(OrderAggregate.class);
    }

    private CreateOrderCommand createCommand(List<OrderLinePayload> lines) {
        return CreateOrderCommand.builder()
                .orderId("o1")
                .customerId("c1")
                .deliveryAddress("12 Rue Mohammed V, Rabat")
                .orderDate("2026-12-17")
                .deliveryDate("2026-12-20")
                .lines(lines)
                .build();
    }

    @Test
    void createOrder_shouldComputeTotalAndEmitOrderCreatedEvent() {
        fixture.givenNoPriorActivity()
                .when(createCommand(LINES))
                .expectEvents(OrderCreatedEvent.builder()
                        .orderId("o1")
                        .customerId("c1")
                        .deliveryAddress("12 Rue Mohammed V, Rabat")
                        .orderDate("2026-12-17")
                        .deliveryDate("2026-12-20")
                        .lines(LINES)
                        .totalAmount(230.0)
                        .build());
    }

    @Test
    void createOrder_withoutLines_shouldThrowException() {
        fixture.givenNoPriorActivity()
                .when(createCommand(List.of()))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void createOrder_withInvalidDiscount_shouldThrowException() {
        List<OrderLinePayload> invalid = List.of(
                OrderLinePayload.builder().productId("p1").quantity(1).unitPrice(100.0).discount(150.0).build());
        fixture.givenNoPriorActivity()
                .when(createCommand(invalid))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void updateStatus_shouldFollowValidLifecycle() {
        fixture.given(new OrderCreatedEvent("o1", "c1", "Rabat", "2026-12-17", "2026-12-20", LINES, 230.0))
                .when(new UpdateOrderStatusCommand("o1", OrderStatus.ACTIVEE))
                .expectEvents(new OrderStatusUpdatedEvent("o1", OrderStatus.ACTIVEE));
    }

    @Test
    void updateStatus_withInvalidTransition_shouldThrowException() {
        fixture.given(new OrderCreatedEvent("o1", "c1", "Rabat", "2026-12-17", "2026-12-20", LINES, 230.0))
                .when(new UpdateOrderStatusCommand("o1", OrderStatus.LIVREE))
                .expectException(IllegalStateException.class);
    }

    @Test
    void cancelOrder_fromCreatedOrActive_shouldBeAllowed() {
        fixture.given(new OrderCreatedEvent("o1", "c1", "Rabat", "2026-12-17", "2026-12-20", LINES, 230.0),
                        new OrderStatusUpdatedEvent("o1", OrderStatus.ACTIVEE))
                .when(new UpdateOrderStatusCommand("o1", OrderStatus.ABANDONNEE))
                .expectEvents(new OrderStatusUpdatedEvent("o1", OrderStatus.ABANDONNEE));
    }

    @Test
    void fullLifecycle_shouldReachDelivered() {
        fixture.given(new OrderCreatedEvent("o1", "c1", "Rabat", "2026-12-17", "2026-12-20", LINES, 230.0),
                        new OrderStatusUpdatedEvent("o1", OrderStatus.ACTIVEE),
                        new OrderStatusUpdatedEvent("o1", OrderStatus.EN_PREPARATION),
                        new OrderStatusUpdatedEvent("o1", OrderStatus.EXPEDIEE))
                .when(new UpdateOrderStatusCommand("o1", OrderStatus.LIVREE))
                .expectEvents(new OrderStatusUpdatedEvent("o1", OrderStatus.LIVREE));
    }

    @Test
    void statusOfDeliveredOrder_cannotChangeAnymore() {
        fixture.given(new OrderCreatedEvent("o1", "c1", "Rabat", "2026-12-17", "2026-12-20", LINES, 230.0),
                        new OrderStatusUpdatedEvent("o1", OrderStatus.ACTIVEE),
                        new OrderStatusUpdatedEvent("o1", OrderStatus.EN_PREPARATION),
                        new OrderStatusUpdatedEvent("o1", OrderStatus.EXPEDIEE),
                        new OrderStatusUpdatedEvent("o1", OrderStatus.LIVREE))
                .when(new UpdateOrderStatusCommand("o1", OrderStatus.ABANDONNEE))
                .expectException(IllegalStateException.class);
    }
}
