package ma.enset.sd.examen.order.command;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderLineRequestDTO {

    @NotBlank(message = "Le produit est obligatoire")
    private String productId;

    @Min(value = 1, message = "La quantite doit etre au moins 1")
    private int quantity;

    @DecimalMin(value = "0.0", message = "La remise doit etre comprise entre 0 et 100")
    @DecimalMax(value = "100.0", message = "La remise doit etre comprise entre 0 et 100")
    private Double discount;
}
