package ma.enset.sd.examen.customer.command;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

/**
 * Commande de creation d'un client.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateCustomerCommand {
    @TargetAggregateIdentifier
    private String customerId;
    private String name;
    private String address;
    private String email;
    private String phone;
}
