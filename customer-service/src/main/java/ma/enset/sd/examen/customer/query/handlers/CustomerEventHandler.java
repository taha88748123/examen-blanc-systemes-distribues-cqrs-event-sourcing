package ma.enset.sd.examen.customer.query.handlers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.sd.examen.customer.event.CustomerCreatedEvent;
import ma.enset.sd.examen.customer.event.CustomerDeletedEvent;
import ma.enset.sd.examen.customer.event.CustomerUpdatedEvent;
import ma.enset.sd.examen.customer.query.entities.Customer;
import ma.enset.sd.examen.customer.query.repositories.CustomerRepository;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Projette les evenements du store d'evenements vers la base relationnelle de lecture.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CustomerEventHandler {

    private final CustomerRepository customerRepository;

    @EventHandler
    public void on(CustomerCreatedEvent event) {
        log.info("Projection CustomerCreatedEvent pour {}", event.getCustomerId());
        customerRepository.save(Customer.builder()
                .id(event.getCustomerId())
                .name(event.getName())
                .address(event.getAddress())
                .email(event.getEmail())
                .phone(event.getPhone())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build());
    }

    @EventHandler
    public void on(CustomerUpdatedEvent event) {
        log.info("Projection CustomerUpdatedEvent pour {}", event.getCustomerId());
        customerRepository.findById(event.getCustomerId()).ifPresent(customer -> {
            customer.setName(event.getName());
            customer.setAddress(event.getAddress());
            customer.setEmail(event.getEmail());
            customer.setPhone(event.getPhone());
            customer.setUpdatedAt(LocalDateTime.now());
            customerRepository.save(customer);
        });
    }

    @EventHandler
    public void on(CustomerDeletedEvent event) {
        log.info("Projection CustomerDeletedEvent pour {}", event.getCustomerId());
        customerRepository.findById(event.getCustomerId()).ifPresent(customerRepository::delete);
    }
}
