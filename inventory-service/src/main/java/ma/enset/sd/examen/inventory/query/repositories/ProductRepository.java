package ma.enset.sd.examen.inventory.query.repositories;

import ma.enset.sd.examen.inventory.enums.ProductState;
import ma.enset.sd.examen.inventory.query.entities.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, String> {

    List<Product> findByCategoryId(String categoryId);

    List<Product> findByState(ProductState state);

    List<Product> findByNameContainsIgnoreCase(String keyword);
}
