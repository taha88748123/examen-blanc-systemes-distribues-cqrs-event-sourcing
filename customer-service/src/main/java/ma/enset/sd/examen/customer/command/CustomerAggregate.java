package ma.enset.sd.examen.customer.command;

import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.sd.examen.customer.event.CustomerCreatedEvent;
import ma.enset.sd.examen.customer.event.CustomerDeletedEvent;
import ma.enset.sd.examen.customer.event.CustomerUpdatedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;

/**
 * Agregat Customer (cote Command) :
 * - les @CommandHandler verifient les regles metier et emettent des evenements (fonction de decision)
 * - les @EventSourcingHandler mutent l'etat de l'agregat (fonction d'evolution)
 */
@Aggregate
@NoArgsConstructor
@Slf4j
public class CustomerAggregate {

    @AggregateIdentifier
    private String customerId;
    private String name;
    private String address;
    private String email;
    private String phone;
    private boolean deleted;

    @CommandHandler
    public CustomerAggregate(CreateCustomerCommand command) {
        if (command.getName() == null || command.getName().isBlank()) {
            throw new IllegalArgumentException("Le nom du client est obligatoire");
        }
        if (command.getEmail() == null || !command.getEmail().matches("^[\\w.+-]+@[\\w-]+\\.[\\w.]+$")) {
            throw new IllegalArgumentException("L'adresse email du client est invalide");
        }
        if (command.getPhone() == null || command.getPhone().isBlank()) {
            throw new IllegalArgumentException("Le telephone du client est obligatoire");
        }
        AggregateLifecycle.apply(CustomerCreatedEvent.builder()
                .customerId(command.getCustomerId())
                .name(command.getName())
                .address(command.getAddress())
                .email(command.getEmail())
                .phone(command.getPhone())
                .build());
    }

    @CommandHandler
    public void handle(UpdateCustomerCommand command) {
        if (deleted) {
            throw new IllegalStateException("Impossible de modifier un client supprime : " + customerId);
        }
        if (command.getName() == null || command.getName().isBlank()) {
            throw new IllegalArgumentException("Le nom du client est obligatoire");
        }
        AggregateLifecycle.apply(CustomerUpdatedEvent.builder()
                .customerId(command.getCustomerId())
                .name(command.getName())
                .address(command.getAddress())
                .email(command.getEmail())
                .phone(command.getPhone())
                .build());
    }

    @CommandHandler
    public void handle(DeleteCustomerCommand command) {
        if (deleted) {
            throw new IllegalStateException("Le client est deja supprime : " + customerId);
        }
        AggregateLifecycle.apply(CustomerDeletedEvent.builder()
                .customerId(command.getCustomerId())
                .build());
    }

    @EventSourcingHandler
    public void on(CustomerCreatedEvent event) {
        this.customerId = event.getCustomerId();
        this.name = event.getName();
        this.address = event.getAddress();
        this.email = event.getEmail();
        this.phone = event.getPhone();
        this.deleted = false;
    }

    @EventSourcingHandler
    public void on(CustomerUpdatedEvent event) {
        this.name = event.getName();
        this.address = event.getAddress();
        this.email = event.getEmail();
        this.phone = event.getPhone();
    }

    @EventSourcingHandler
    public void on(CustomerDeletedEvent event) {
        this.deleted = true;
    }
}
