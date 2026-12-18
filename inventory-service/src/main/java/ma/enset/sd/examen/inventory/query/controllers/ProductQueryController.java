package ma.enset.sd.examen.inventory.query.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.enset.sd.examen.inventory.enums.ProductState;
import ma.enset.sd.examen.inventory.exceptions.ResourceNotFoundException;
import ma.enset.sd.examen.inventory.query.dtos.ProductResponseDTO;
import ma.enset.sd.examen.inventory.query.queries.GetAllProductsQuery;
import ma.enset.sd.examen.inventory.query.queries.GetProductByIdQuery;
import ma.enset.sd.examen.inventory.query.queries.GetProductsByCategoryQuery;
import ma.enset.sd.examen.inventory.query.queries.GetProductsByStateQuery;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(name = "Products - Query", description = "Consultation des produits")
public class ProductQueryController {

    private final QueryGateway queryGateway;

    @GetMapping
    @Operation(summary = "Lister tous les produits")
    public List<ProductResponseDTO> getAllProducts() {
        return queryGateway.query(new GetAllProductsQuery(),
                ResponseTypes.multipleInstancesOf(ProductResponseDTO.class)).join();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un produit par son identifiant")
    public ProductResponseDTO getProductById(@PathVariable String id) {
        ProductResponseDTO product = queryGateway.query(new GetProductByIdQuery(id),
                ResponseTypes.instanceOf(ProductResponseDTO.class)).join();
        if (product == null) {
            throw new ResourceNotFoundException("Produit introuvable : " + id);
        }
        return product;
    }

    @GetMapping("/by-category/{categoryId}")
    @Operation(summary = "Lister les produits d'une categorie")
    public List<ProductResponseDTO> getProductsByCategory(@PathVariable String categoryId) {
        return queryGateway.query(new GetProductsByCategoryQuery(categoryId),
                ResponseTypes.multipleInstancesOf(ProductResponseDTO.class)).join();
    }

    @GetMapping("/by-state")
    @Operation(summary = "Lister les produits par etat (DISPONIBLE, RUPTURE, PRODUCTION, ABANDON)")
    public List<ProductResponseDTO> getProductsByState(@RequestParam ProductState state) {
        return queryGateway.query(new GetProductsByStateQuery(state),
                ResponseTypes.multipleInstancesOf(ProductResponseDTO.class)).join();
    }
}
