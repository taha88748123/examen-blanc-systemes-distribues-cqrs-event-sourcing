package ma.enset.sd.examen.inventory.command;

import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.sd.examen.inventory.enums.ProductState;
import ma.enset.sd.examen.inventory.event.ProductCreatedEvent;
import ma.enset.sd.examen.inventory.event.ProductDeletedEvent;
import ma.enset.sd.examen.inventory.event.ProductUpdatedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;

@Aggregate
@NoArgsConstructor
@Slf4j
public class ProductAggregate {

    @AggregateIdentifier
    private String productId;
    private String name;
    private double price;
    private int stockQuantity;
    private ProductState state;
    private String categoryId;
    private boolean deleted;

    @CommandHandler
    public ProductAggregate(CreateProductCommand command) {
        validate(command.getName(), command.getPrice(), command.getStockQuantity(), command.getState(), command.getCategoryId());
        AggregateLifecycle.apply(ProductCreatedEvent.builder()
                .productId(command.getProductId())
                .name(command.getName())
                .price(command.getPrice())
                .stockQuantity(command.getStockQuantity())
                .state(command.getState())
                .categoryId(command.getCategoryId())
                .build());
    }

    @CommandHandler
    public void handle(UpdateProductCommand command) {
        if (deleted) {
            throw new IllegalStateException("Impossible de modifier un produit supprime : " + productId);
        }
        validate(command.getName(), command.getPrice(), command.getStockQuantity(), command.getState(), command.getCategoryId());
        AggregateLifecycle.apply(ProductUpdatedEvent.builder()
                .productId(command.getProductId())
                .name(command.getName())
                .price(command.getPrice())
                .stockQuantity(command.getStockQuantity())
                .state(command.getState())
                .categoryId(command.getCategoryId())
                .build());
    }

    @CommandHandler
    public void handle(DeleteProductCommand command) {
        if (deleted) {
            throw new IllegalStateException("Le produit est deja supprime : " + productId);
        }
        AggregateLifecycle.apply(ProductDeletedEvent.builder().productId(command.getProductId()).build());
    }

    private void validate(String name, double price, int stockQuantity, ProductState state, String categoryId) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Le nom du produit est obligatoire");
        }
        if (price < 0) {
            throw new IllegalArgumentException("Le prix du produit doit etre positif ou nul");
        }
        if (stockQuantity < 0) {
            throw new IllegalArgumentException("La quantite en stock doit etre positive ou nulle");
        }
        if (state == null) {
            throw new IllegalArgumentException("L'etat du produit est obligatoire");
        }
        if (categoryId == null || categoryId.isBlank()) {
            throw new IllegalArgumentException("La categorie du produit est obligatoire");
        }
    }

    @EventSourcingHandler
    public void on(ProductCreatedEvent event) {
        this.productId = event.getProductId();
        this.name = event.getName();
        this.price = event.getPrice();
        this.stockQuantity = event.getStockQuantity();
        this.state = event.getState();
        this.categoryId = event.getCategoryId();
        this.deleted = false;
    }

    @EventSourcingHandler
    public void on(ProductUpdatedEvent event) {
        this.name = event.getName();
        this.price = event.getPrice();
        this.stockQuantity = event.getStockQuantity();
        this.state = event.getState();
        this.categoryId = event.getCategoryId();
    }

    @EventSourcingHandler
    public void on(ProductDeletedEvent event) {
        this.deleted = true;
    }
}
