package ma.enset.sd.examen.inventory.command;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateCategoryRequestDTO {

    @NotBlank(message = "Le nom est obligatoire")
    private String name;

    private String description;
}
