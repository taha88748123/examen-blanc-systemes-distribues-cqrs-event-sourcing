package ma.enset.sd.examen.order.query.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderLineResponseDTO {
    private Long id;
    private String productId;
    private String productName;
    private int quantity;
    private double unitPrice;
    private double discount;
    private double lineTotal;
}
