package ma.enset.sd.examen.customer.query.handlers;

import lombok.RequiredArgsConstructor;
import ma.enset.sd.examen.customer.query.dtos.CustomerResponseDTO;
import ma.enset.sd.examen.customer.query.queries.GetAllCustomersQuery;
import ma.enset.sd.examen.customer.query.queries.GetCustomerByIdQuery;
import ma.enset.sd.examen.customer.query.repositories.CustomerRepository;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class CustomerQueryHandler {

    private final CustomerRepository customerRepository;

    @QueryHandler
    public List<CustomerResponseDTO> handle(GetAllCustomersQuery query) {
        return customerRepository.findAll()
                .stream()
                .map(CustomerResponseDTO::fromEntity)
                .toList();
    }

    @QueryHandler
    public CustomerResponseDTO handle(GetCustomerByIdQuery query) {
        return customerRepository.findById(query.customerId())
                .map(CustomerResponseDTO::fromEntity)
                .orElse(null);
    }
}
