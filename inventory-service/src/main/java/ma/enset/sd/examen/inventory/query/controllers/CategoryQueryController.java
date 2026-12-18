package ma.enset.sd.examen.inventory.query.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.enset.sd.examen.inventory.exceptions.ResourceNotFoundException;
import ma.enset.sd.examen.inventory.query.dtos.CategoryResponseDTO;
import ma.enset.sd.examen.inventory.query.queries.GetAllCategoriesQuery;
import ma.enset.sd.examen.inventory.query.queries.GetCategoryByIdQuery;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
@Tag(name = "Categories - Query", description = "Consultation des categories")
public class CategoryQueryController {

    private final QueryGateway queryGateway;

    @GetMapping
    @Operation(summary = "Lister toutes les categories")
    public List<CategoryResponseDTO> getAllCategories() {
        return queryGateway.query(new GetAllCategoriesQuery(),
                ResponseTypes.multipleInstancesOf(CategoryResponseDTO.class)).join();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une categorie par son identifiant")
    public CategoryResponseDTO getCategoryById(@PathVariable String id) {
        CategoryResponseDTO category = queryGateway.query(new GetCategoryByIdQuery(id),
                ResponseTypes.instanceOf(CategoryResponseDTO.class)).join();
        if (category == null) {
            throw new ResourceNotFoundException("Categorie introuvable : " + id);
        }
        return category;
    }
}
