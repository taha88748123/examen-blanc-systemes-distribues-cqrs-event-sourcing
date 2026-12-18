package ma.enset.sd.examen.customer.query.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.enset.sd.examen.customer.exceptions.CustomerNotFoundException;
import ma.enset.sd.examen.customer.query.dtos.CustomerResponseDTO;
import ma.enset.sd.examen.customer.query.queries.GetAllCustomersQuery;
import ma.enset.sd.examen.customer.query.queries.GetCustomerByIdQuery;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controleur REST du cote Query : consultation des projections via le Query Bus.
 */
@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Tag(name = "Customers - Query", description = "Consultation des clients (Query Side)")
public class CustomerQueryController {

    private final QueryGateway queryGateway;

    @GetMapping
    @Operation(summary = "Lister tous les clients")
    public List<CustomerResponseDTO> getAllCustomers() {
        return queryGateway.query(new GetAllCustomersQuery(),
                ResponseTypes.multipleInstancesOf(CustomerResponseDTO.class)).join();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un client par son identifiant")
    public CustomerResponseDTO getCustomerById(@PathVariable String id) {
        CustomerResponseDTO customer = queryGateway.query(new GetCustomerByIdQuery(id),
                ResponseTypes.instanceOf(CustomerResponseDTO.class)).join();
        if (customer == null) {
            throw new CustomerNotFoundException(id);
        }
        return customer;
    }
}
