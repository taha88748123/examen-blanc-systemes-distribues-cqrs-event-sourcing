package ma.enset.sd.examen.inventory;

import ma.enset.sd.examen.inventory.command.CreateProductCommand;
import ma.enset.sd.examen.inventory.command.DeleteProductCommand;
import ma.enset.sd.examen.inventory.command.ProductAggregate;
import ma.enset.sd.examen.inventory.command.UpdateProductCommand;
import ma.enset.sd.examen.inventory.enums.ProductState;
import ma.enset.sd.examen.inventory.event.ProductCreatedEvent;
import ma.enset.sd.examen.inventory.event.ProductDeletedEvent;
import ma.enset.sd.examen.inventory.event.ProductUpdatedEvent;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProductAggregateTest {

    private FixtureConfiguration<ProductAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(ProductAggregate.class);
    }

    @Test
    void createProduct_shouldEmitProductCreatedEvent() {
        fixture.givenNoPriorActivity()
                .when(new CreateProductCommand("p1", "Laptop HP", 8500.0, 20, ProductState.DISPONIBLE, "cat1"))
                .expectEvents(new ProductCreatedEvent("p1", "Laptop HP", 8500.0, 20, ProductState.DISPONIBLE, "cat1"));
    }

    @Test
    void createProduct_withNegativePrice_shouldThrowException() {
        fixture.givenNoPriorActivity()
                .when(new CreateProductCommand("p1", "Laptop HP", -1, 20, ProductState.DISPONIBLE, "cat1"))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void createProduct_withoutCategory_shouldThrowException() {
        fixture.givenNoPriorActivity()
                .when(new CreateProductCommand("p1", "Laptop HP", 100, 20, ProductState.DISPONIBLE, " "))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void updateProduct_shouldEmitProductUpdatedEvent() {
        fixture.given(new ProductCreatedEvent("p1", "Laptop HP", 8500.0, 20, ProductState.DISPONIBLE, "cat1"))
                .when(new UpdateProductCommand("p1", "Laptop HP Pro", 9200.0, 15, ProductState.PRODUCTION, "cat1"))
                .expectEvents(new ProductUpdatedEvent("p1", "Laptop HP Pro", 9200.0, 15, ProductState.PRODUCTION, "cat1"));
    }

    @Test
    void deleteProduct_shouldEmitProductDeletedEvent() {
        fixture.given(new ProductCreatedEvent("p1", "Laptop HP", 8500.0, 20, ProductState.DISPONIBLE, "cat1"))
                .when(new DeleteProductCommand("p1"))
                .expectEvents(new ProductDeletedEvent("p1"));
    }

    @Test
    void updateDeletedProduct_shouldThrowException() {
        fixture.given(new ProductCreatedEvent("p1", "Laptop HP", 8500.0, 20, ProductState.DISPONIBLE, "cat1"),
                        new ProductDeletedEvent("p1"))
                .when(new UpdateProductCommand("p1", "Laptop HP", 8500.0, 20, ProductState.DISPONIBLE, "cat1"))
                .expectException(IllegalStateException.class);
    }
}
