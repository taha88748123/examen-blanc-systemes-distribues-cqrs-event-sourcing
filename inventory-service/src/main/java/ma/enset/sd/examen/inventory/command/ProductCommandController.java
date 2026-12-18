package ma.enset.sd.examen.inventory.command;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.enset.sd.examen.inventory.query.dtos.ProductResponseDTO;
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

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(name = "Products - Command", description = "Creation, mise a jour et suppression des produits")
public class ProductCommandController {

    private final CommandGateway commandGateway;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer un produit")
    public ProductResponseDTO createProduct(@Valid @RequestBody CreateProductRequestDTO request) {
        String productId = UUID.randomUUID().toString();
        commandGateway.sendAndWait(CreateProductCommand.builder()
                .productId(productId)
                .name(request.getName())
                .price(request.getPrice())
                .stockQuantity(request.getStockQuantity())
                .state(request.getState())
                .categoryId(request.getCategoryId())
                .build());
        return ProductResponseDTO.builder()
                .id(productId)
                .name(request.getName())
                .price(request.getPrice())
                .stockQuantity(request.getStockQuantity())
                .state(request.getState())
                .categoryId(request.getCategoryId())
                .build();
    }

    @PutMapping("/{id}")
    @Operation(summary = "Mettre a jour un produit")
    public ProductResponseDTO updateProduct(@PathVariable String id, @Valid @RequestBody UpdateProductRequestDTO request) {
        commandGateway.sendAndWait(UpdateProductCommand.builder()
                .productId(id)
                .name(request.getName())
                .price(request.getPrice())
                .stockQuantity(request.getStockQuantity())
                .state(request.getState())
                .categoryId(request.getCategoryId())
                .build());
        return ProductResponseDTO.builder()
                .id(id)
                .name(request.getName())
                .price(request.getPrice())
                .stockQuantity(request.getStockQuantity())
                .state(request.getState())
                .categoryId(request.getCategoryId())
                .build();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un produit")
    public void deleteProduct(@PathVariable String id) {
        commandGateway.sendAndWait(new DeleteProductCommand(id));
    }
}
