package ma.enset.sd.examen.inventory.query.handlers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.sd.examen.inventory.event.CategoryCreatedEvent;
import ma.enset.sd.examen.inventory.event.CategoryDeletedEvent;
import ma.enset.sd.examen.inventory.event.CategoryUpdatedEvent;
import ma.enset.sd.examen.inventory.event.ProductCreatedEvent;
import ma.enset.sd.examen.inventory.event.ProductDeletedEvent;
import ma.enset.sd.examen.inventory.event.ProductUpdatedEvent;
import ma.enset.sd.examen.inventory.query.entities.Category;
import ma.enset.sd.examen.inventory.query.entities.Product;
import ma.enset.sd.examen.inventory.query.repositories.CategoryRepository;
import ma.enset.sd.examen.inventory.query.repositories.ProductRepository;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

/**
 * Projette les evenements Categories / Produits dans la base de lecture.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class InventoryEventHandler {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    // ---------- Categories ----------

    @EventHandler
    public void on(CategoryCreatedEvent event) {
        log.info("Projection CategoryCreatedEvent {}", event.getCategoryId());
        categoryRepository.save(Category.builder()
                .id(event.getCategoryId())
                .name(event.getName())
                .description(event.getDescription())
                .build());
    }

    @EventHandler
    public void on(CategoryUpdatedEvent event) {
        log.info("Projection CategoryUpdatedEvent {}", event.getCategoryId());
        categoryRepository.findById(event.getCategoryId()).ifPresent(category -> {
            category.setName(event.getName());
            category.setDescription(event.getDescription());
            categoryRepository.save(category);
        });
    }

    @EventHandler
    public void on(CategoryDeletedEvent event) {
        log.info("Projection CategoryDeletedEvent {}", event.getCategoryId());
        categoryRepository.findById(event.getCategoryId()).ifPresent(categoryRepository::delete);
    }

    // ---------- Produits ----------

    @EventHandler
    public void on(ProductCreatedEvent event) {
        log.info("Projection ProductCreatedEvent {}", event.getProductId());
        productRepository.save(Product.builder()
                .id(event.getProductId())
                .name(event.getName())
                .price(event.getPrice())
                .stockQuantity(event.getStockQuantity())
                .state(event.getState())
                .categoryId(event.getCategoryId())
                .build());
    }

    @EventHandler
    public void on(ProductUpdatedEvent event) {
        log.info("Projection ProductUpdatedEvent {}", event.getProductId());
        productRepository.findById(event.getProductId()).ifPresent(product -> {
            product.setName(event.getName());
            product.setPrice(event.getPrice());
            product.setStockQuantity(event.getStockQuantity());
            product.setState(event.getState());
            product.setCategoryId(event.getCategoryId());
            productRepository.save(product);
        });
    }

    @EventHandler
    public void on(ProductDeletedEvent event) {
        log.info("Projection ProductDeletedEvent {}", event.getProductId());
        productRepository.findById(event.getProductId()).ifPresent(productRepository::delete);
    }
}
