package ma.enset.sd.examen.customer.command;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.enset.sd.examen.customer.query.dtos.CustomerResponseDTO;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Controleur REST du cote Command : chaque requete est transformee en commande
 * et envoyee sur le Command Bus via CommandGateway.
 */
@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Tag(name = "Customers - Command", description = "Creation, mise a jour et suppression des clients (Command Side)")
public class CustomerCommandController {

    private final CommandGateway commandGateway;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer un client")
    public CustomerResponseDTO createCustomer(@Valid @RequestBody CreateCustomerRequestDTO request) {
        String customerId = UUID.randomUUID().toString();
        commandGateway.sendAndWait(CreateCustomerCommand.builder()
                .customerId(customerId)
                .name(request.getName())
                .address(request.getAddress())
                .email(request.getEmail())
                .phone(request.getPhone())
                .build());
        return CustomerResponseDTO.builder()
                .id(customerId)
                .name(request.getName())
                .address(request.getAddress())
                .email(request.getEmail())
                .phone(request.getPhone())
                .build();
    }

    @PutMapping("/{id}")
    @Operation(summary = "Mettre a jour un client")
    public CustomerResponseDTO updateCustomer(@PathVariable String id, @Valid @RequestBody UpdateCustomerRequestDTO request) {
        commandGateway.sendAndWait(UpdateCustomerCommand.builder()
                .customerId(id)
                .name(request.getName())
                .address(request.getAddress())
                .email(request.getEmail())
                .phone(request.getPhone())
                .build());
        return CustomerResponseDTO.builder()
                .id(id)
                .name(request.getName())
                .address(request.getAddress())
                .email(request.getEmail())
                .phone(request.getPhone())
                .build();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un client")
    public void deleteCustomer(@PathVariable String id) {
        commandGateway.sendAndWait(new DeleteCustomerCommand(id));
    }
}
