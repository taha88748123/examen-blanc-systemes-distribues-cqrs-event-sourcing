package ma.enset.sd.examen.customer.command;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

/**
 * Commande de suppression d'un client.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeleteCustomerCommand {
    @TargetAggregateIdentifier
    private String customerId;
}
