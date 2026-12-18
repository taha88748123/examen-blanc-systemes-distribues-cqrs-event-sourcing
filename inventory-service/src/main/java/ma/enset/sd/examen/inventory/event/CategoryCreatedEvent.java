package ma.enset.sd.examen.inventory.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CategoryCreatedEvent {
    private String categoryId;
    private String name;
    private String description;
}
