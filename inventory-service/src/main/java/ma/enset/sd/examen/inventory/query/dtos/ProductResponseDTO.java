package ma.enset.sd.examen.inventory.query.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.enset.sd.examen.inventory.enums.ProductState;
import ma.enset.sd.examen.inventory.query.entities.Product;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductResponseDTO {
    private String id;
    private String name;
    private double price;
    private int stockQuantity;
    private ProductState state;
    private String categoryId;
    private String categoryName;

    public static ProductResponseDTO fromEntity(Product product, String categoryName) {
        return ProductResponseDTO.builder()
                .id(product.getId())
                .name(product.getName())
                .price(product.getPrice())
                .stockQuantity(product.getStockQuantity())
                .state(product.getState())
                .categoryId(product.getCategoryId())
                .categoryName(categoryName)
                .build();
    }
}
