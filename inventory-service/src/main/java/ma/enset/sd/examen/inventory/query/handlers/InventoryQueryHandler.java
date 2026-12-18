package ma.enset.sd.examen.inventory.query.handlers;

import lombok.RequiredArgsConstructor;
import ma.enset.sd.examen.inventory.query.dtos.CategoryResponseDTO;
import ma.enset.sd.examen.inventory.query.dtos.ProductResponseDTO;
import ma.enset.sd.examen.inventory.query.entities.Category;
import ma.enset.sd.examen.inventory.query.entities.Product;
import ma.enset.sd.examen.inventory.query.queries.GetAllCategoriesQuery;
import ma.enset.sd.examen.inventory.query.queries.GetAllProductsQuery;
import ma.enset.sd.examen.inventory.query.queries.GetCategoryByIdQuery;
import ma.enset.sd.examen.inventory.query.queries.GetProductByIdQuery;
import ma.enset.sd.examen.inventory.query.queries.GetProductsByCategoryQuery;
import ma.enset.sd.examen.inventory.query.queries.GetProductsByStateQuery;
import ma.enset.sd.examen.inventory.query.repositories.CategoryRepository;
import ma.enset.sd.examen.inventory.query.repositories.ProductRepository;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class InventoryQueryHandler {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    // ---------- Categories ----------

    @QueryHandler
    public List<CategoryResponseDTO> handle(GetAllCategoriesQuery query) {
        return categoryRepository.findAll().stream().map(CategoryResponseDTO::fromEntity).toList();
    }

    @QueryHandler
    public CategoryResponseDTO handle(GetCategoryByIdQuery query) {
        return categoryRepository.findById(query.categoryId()).map(CategoryResponseDTO::fromEntity).orElse(null);
    }

    // ---------- Produits ----------

    @QueryHandler
    public List<ProductResponseDTO> handle(GetAllProductsQuery query) {
        return productRepository.findAll().stream().map(this::toProductDTO).toList();
    }

    @QueryHandler
    public ProductResponseDTO handle(GetProductByIdQuery query) {
        return productRepository.findById(query.productId()).map(this::toProductDTO).orElse(null);
    }

    @QueryHandler
    public List<ProductResponseDTO> handle(GetProductsByCategoryQuery query) {
        return productRepository.findByCategoryId(query.categoryId()).stream().map(this::toProductDTO).toList();
    }

    @QueryHandler
    public List<ProductResponseDTO> handle(GetProductsByStateQuery query) {
        return productRepository.findByState(query.state()).stream().map(this::toProductDTO).toList();
    }

    private ProductResponseDTO toProductDTO(Product product) {
        String categoryName = product.getCategoryId() == null ? null :
                categoryRepository.findById(product.getCategoryId()).map(Category::getName).orElse(null);
        return ProductResponseDTO.fromEntity(product, categoryName);
    }
}
