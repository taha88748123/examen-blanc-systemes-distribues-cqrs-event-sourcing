package ma.enset.sd.examen.order.query.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.enset.sd.examen.order.enums.OrderStatus;

import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderResponseDTO {
    private String id;
    private String customerId;
    private String customerName;
    private String deliveryAddress;
    private LocalDate orderDate;
    private LocalDate deliveryDate;
    private OrderStatus status;
    private double totalAmount;
    private List<OrderLineResponseDTO> lines;
}
