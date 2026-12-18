package ma.enset.sd.examen.inventory.command;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.enset.sd.examen.inventory.query.dtos.CategoryResponseDTO;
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
@RequestMapping("/api/categories")
@RequiredArgsConstructor
@Tag(name = "Categories - Command", description = "Creation, mise a jour et suppression des categories")
public class CategoryCommandController {

    private final CommandGateway commandGateway;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer une categorie")
    public CategoryResponseDTO createCategory(@Valid @RequestBody CreateCategoryRequestDTO request) {
        String categoryId = UUID.randomUUID().toString();
        commandGateway.sendAndWait(CreateCategoryCommand.builder()
                .categoryId(categoryId)
                .name(request.getName())
                .description(request.getDescription())
                .build());
        return CategoryResponseDTO.builder()
                .id(categoryId)
                .name(request.getName())
                .description(request.getDescription())
                .build();
    }

    @PutMapping("/{id}")
    @Operation(summary = "Mettre a jour une categorie")
    public CategoryResponseDTO updateCategory(@PathVariable String id, @Valid @RequestBody UpdateCategoryRequestDTO request) {
        commandGateway.sendAndWait(UpdateCategoryCommand.builder()
                .categoryId(id)
                .name(request.getName())
                .description(request.getDescription())
                .build());
        return CategoryResponseDTO.builder()
                .id(id)
                .name(request.getName())
                .description(request.getDescription())
                .build();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une categorie")
    public void deleteCategory(@PathVariable String id) {
        commandGateway.sendAndWait(new DeleteCategoryCommand(id));
    }
}
