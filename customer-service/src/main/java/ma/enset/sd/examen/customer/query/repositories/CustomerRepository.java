package ma.enset.sd.examen.customer.query.repositories;

import ma.enset.sd.examen.customer.query.entities.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CustomerRepository extends JpaRepository<Customer, String> {

    List<Customer> findByNameContainsIgnoreCase(String keyword);

    boolean existsByEmail(String email);
}
