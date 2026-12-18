package ma.enset.sd.examen.inventory.command;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.enset.sd.examen.inventory.enums.ProductState;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateProductRequestDTO {

    @NotBlank(message = "Le nom est obligatoire")
    private String name;

    @PositiveOrZero(message = "Le prix doit etre positif ou nul")
    private double price;

    @Min(value = 0, message = "La quantite en stock doit etre positive ou nulle")
    private int stockQuantity;

    @NotNull(message = "L'etat du produit est obligatoire")
    private ProductState state;

    @NotBlank(message = "L'identifiant de la categorie est obligatoire")
    private String categoryId;
}
