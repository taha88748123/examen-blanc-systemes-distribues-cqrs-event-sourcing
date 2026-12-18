package ma.enset.sd.examen.order.command;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateOrderRequestDTO {

    @NotBlank(message = "Le client est obligatoire")
    private String customerId;

    @NotBlank(message = "L'adresse de livraison est obligatoire")
    private String deliveryAddress;

    /** Date de livraison souhaitee (optionnelle, par defaut J+3). */
    private LocalDate deliveryDate;

    @Valid
    @NotEmpty(message = "La commande doit contenir au moins une ligne")
    private List<OrderLineRequestDTO> lines;
}
