package ma.enset.sd.examen.inventory.query.repositories;

import ma.enset.sd.examen.inventory.query.entities.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, String> {
}
