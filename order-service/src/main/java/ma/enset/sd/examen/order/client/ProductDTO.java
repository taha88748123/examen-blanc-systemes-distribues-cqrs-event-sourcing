package ma.enset.sd.examen.order.client;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductDTO {
    private String id;
    private String name;
    private double price;
    private int stockQuantity;
    private String state;
    private String categoryId;
    private String categoryName;
}
