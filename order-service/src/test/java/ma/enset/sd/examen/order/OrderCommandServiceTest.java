package ma.enset.sd.examen.order;

import feign.FeignException;
import feign.Request;
import ma.enset.sd.examen.order.client.CustomerClient;
import ma.enset.sd.examen.order.client.CustomerDTO;
import ma.enset.sd.examen.order.client.ProductClient;
import ma.enset.sd.examen.order.client.ProductDTO;
import ma.enset.sd.examen.order.command.CreateOrderCommand;
import ma.enset.sd.examen.order.command.CreateOrderRequestDTO;
import ma.enset.sd.examen.order.command.OrderCommandService;
import ma.enset.sd.examen.order.command.OrderLineRequestDTO;
import ma.enset.sd.examen.order.enums.OrderStatus;
import ma.enset.sd.examen.order.exceptions.InvalidOrderException;
import ma.enset.sd.examen.order.query.dtos.OrderResponseDTO;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderCommandServiceTest {

    @Mock
    private CommandGateway commandGateway;
    @Mock
    private CustomerClient customerClient;
    @Mock
    private ProductClient productClient;

    @InjectMocks
    private OrderCommandService orderCommandService;

    private CustomerDTO customer;
    private ProductDTO product;

    @BeforeEach
    void setUp() {
        customer = CustomerDTO.builder().id("c1").name("Ali Benali").email("ali@enset.ma").build();
        product = ProductDTO.builder().id("p1").name("Laptop HP").price(8500.0).stockQuantity(10)
                .state("DISPONIBLE").categoryId("cat1").categoryName("Informatique").build();
    }

    private CreateOrderRequestDTO request(int quantity, double discount) {
        return CreateOrderRequestDTO.builder()
                .customerId("c1")
                .deliveryAddress("12 Rue Mohammed V, Rabat")
                .deliveryDate(LocalDate.of(2026, 12, 20))
                .lines(List.of(OrderLineRequestDTO.builder().productId("p1").quantity(quantity).discount(discount).build()))
                .build();
    }

    @Test
    void createOrder_shouldCallFeignThenSendAxonCommand() {
        when(customerClient.getCustomer("c1")).thenReturn(customer);
        when(productClient.getProduct("p1")).thenReturn(product);

        OrderResponseDTO response = orderCommandService.createOrder(request(2, 10.0));

        ArgumentCaptor<CreateOrderCommand> captor = ArgumentCaptor.forClass(CreateOrderCommand.class);
        verify(commandGateway).sendAndWait(captor.capture());
        CreateOrderCommand command = captor.getValue();

        assertThat(command.getCustomerId()).isEqualTo("c1");
        assertThat(command.getLines()).hasSize(1);
        assertThat(command.getLines().get(0).getUnitPrice()).isEqualTo(8500.0);
        assertThat(command.getLines().get(0).getDiscount()).isEqualTo(10.0);
        assertThat(command.getDeliveryDate()).isEqualTo("2026-12-20");

        assertThat(response.getStatus()).isEqualTo(OrderStatus.CREE);
        assertThat(response.getCustomerName()).isEqualTo("Ali Benali");
        assertThat(response.getTotalAmount()).isEqualTo(15300.0); // 2 * 8500 * 0.9
    }

    @Test
    void createOrder_whenCustomerNotFound_shouldThrowInvalidOrderException() {
        FeignException notFound = feignException(404, "Not Found");
        when(customerClient.getCustomer("c1")).thenThrow(notFound);

        assertThatThrownBy(() -> orderCommandService.createOrder(request(1, 0)))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessageContaining("Client introuvable");
    }

    @Test
    void createOrder_whenProductOutOfStock_shouldThrowInvalidOrderException() {
        when(customerClient.getCustomer("c1")).thenReturn(customer);
        product.setStockQuantity(1);
        when(productClient.getProduct("p1")).thenReturn(product);

        assertThatThrownBy(() -> orderCommandService.createOrder(request(5, 0)))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessageContaining("Stock insuffisant");
    }

    @Test
    void createOrder_whenProductInRupture_shouldThrowInvalidOrderException() {
        when(customerClient.getCustomer("c1")).thenReturn(customer);
        product.setState("RUPTURE");
        when(productClient.getProduct("p1")).thenReturn(product);

        assertThatThrownBy(() -> orderCommandService.createOrder(request(1, 0)))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessageContaining("pas commandable");
    }

    @Test
    void updateOrderStatus_shouldSendUpdateCommand() {
        OrderResponseDTO response = orderCommandService.updateOrderStatus("o1", OrderStatus.EXPEDIEE);

        verify(commandGateway).sendAndWait(any());
        assertThat(response.getStatus()).isEqualTo(OrderStatus.EXPEDIEE);
        assertThat(response.getId()).isEqualTo("o1");
    }

    private FeignException feignException(int status, String message) {
        Request request = Request.create(Request.HttpMethod.GET, "http://localhost/api",
                new HashMap<>(), null, StandardCharsets.UTF_8, null);
        return new FeignException(status, message, request, null, new HashMap<>()) {
        };
    }
}
