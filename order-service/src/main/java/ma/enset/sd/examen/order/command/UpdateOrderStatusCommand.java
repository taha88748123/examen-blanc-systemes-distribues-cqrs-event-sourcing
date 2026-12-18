package ma.enset.sd.examen.order.command;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.enset.sd.examen.order.enums.OrderStatus;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateOrderStatusCommand {
    @TargetAggregateIdentifier
    private String orderId;
    private OrderStatus newStatus;
}
