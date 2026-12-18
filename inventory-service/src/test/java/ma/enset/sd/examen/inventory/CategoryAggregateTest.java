package ma.enset.sd.examen.inventory;

import ma.enset.sd.examen.inventory.command.CategoryAggregate;
import ma.enset.sd.examen.inventory.command.CreateCategoryCommand;
import ma.enset.sd.examen.inventory.command.DeleteCategoryCommand;
import ma.enset.sd.examen.inventory.command.UpdateCategoryCommand;
import ma.enset.sd.examen.inventory.event.CategoryCreatedEvent;
import ma.enset.sd.examen.inventory.event.CategoryDeletedEvent;
import ma.enset.sd.examen.inventory.event.CategoryUpdatedEvent;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CategoryAggregateTest {

    private FixtureConfiguration<CategoryAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(CategoryAggregate.class);
    }

    @Test
    void createCategory_shouldEmitCategoryCreatedEvent() {
        fixture.givenNoPriorActivity()
                .when(new CreateCategoryCommand("cat1", "Informatique", "Materiel informatique"))
                .expectEvents(new CategoryCreatedEvent("cat1", "Informatique", "Materiel informatique"));
    }

    @Test
    void createCategory_withBlankName_shouldThrowException() {
        fixture.givenNoPriorActivity()
                .when(new CreateCategoryCommand("cat1", "", "Description"))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void updateCategory_shouldEmitCategoryUpdatedEvent() {
        fixture.given(new CategoryCreatedEvent("cat1", "Informatique", "Materiel"))
                .when(new UpdateCategoryCommand("cat1", "High-Tech", "Nouvelle description"))
                .expectEvents(new CategoryUpdatedEvent("cat1", "High-Tech", "Nouvelle description"));
    }

    @Test
    void deleteCategory_shouldEmitCategoryDeletedEvent() {
        fixture.given(new CategoryCreatedEvent("cat1", "Informatique", "Materiel"))
                .when(new DeleteCategoryCommand("cat1"))
                .expectEvents(new CategoryDeletedEvent("cat1"));
    }
}
