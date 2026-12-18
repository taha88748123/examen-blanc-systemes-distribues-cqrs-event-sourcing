package ma.enset.sd.examen.inventory.command;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeleteCategoryCommand {
    @TargetAggregateIdentifier
    private String categoryId;
}
