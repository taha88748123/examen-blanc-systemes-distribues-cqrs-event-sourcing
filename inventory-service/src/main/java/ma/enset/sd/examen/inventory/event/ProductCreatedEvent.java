package ma.enset.sd.examen.inventory.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.enset.sd.examen.inventory.enums.ProductState;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductCreatedEvent {
    private String productId;
    private String name;
    private double price;
    private int stockQuantity;
    private ProductState state;
    private String categoryId;
}
