package ma.enset.sd.examen.inventory.command;

import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.sd.examen.inventory.event.CategoryCreatedEvent;
import ma.enset.sd.examen.inventory.event.CategoryDeletedEvent;
import ma.enset.sd.examen.inventory.event.CategoryUpdatedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;

@Aggregate
@NoArgsConstructor
@Slf4j
public class CategoryAggregate {

    @AggregateIdentifier
    private String categoryId;
    private String name;
    private String description;
    private boolean deleted;

    @CommandHandler
    public CategoryAggregate(CreateCategoryCommand command) {
        if (command.getName() == null || command.getName().isBlank()) {
            throw new IllegalArgumentException("Le nom de la categorie est obligatoire");
        }
        AggregateLifecycle.apply(CategoryCreatedEvent.builder()
                .categoryId(command.getCategoryId())
                .name(command.getName())
                .description(command.getDescription())
                .build());
    }

    @CommandHandler
    public void handle(UpdateCategoryCommand command) {
        if (deleted) {
            throw new IllegalStateException("Impossible de modifier une categorie supprimee : " + categoryId);
        }
        if (command.getName() == null || command.getName().isBlank()) {
            throw new IllegalArgumentException("Le nom de la categorie est obligatoire");
        }
        AggregateLifecycle.apply(CategoryUpdatedEvent.builder()
                .categoryId(command.getCategoryId())
                .name(command.getName())
                .description(command.getDescription())
                .build());
    }

    @CommandHandler
    public void handle(DeleteCategoryCommand command) {
        if (deleted) {
            throw new IllegalStateException("La categorie est deja supprimee : " + categoryId);
        }
        AggregateLifecycle.apply(CategoryDeletedEvent.builder().categoryId(command.getCategoryId()).build());
    }

    @EventSourcingHandler
    public void on(CategoryCreatedEvent event) {
        this.categoryId = event.getCategoryId();
        this.name = event.getName();
        this.description = event.getDescription();
        this.deleted = false;
    }

    @EventSourcingHandler
    public void on(CategoryUpdatedEvent event) {
        this.name = event.getName();
        this.description = event.getDescription();
    }

    @EventSourcingHandler
    public void on(CategoryDeletedEvent event) {
        this.deleted = true;
    }
}
