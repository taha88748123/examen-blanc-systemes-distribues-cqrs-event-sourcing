package ma.enset.sd.examen.order.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Ligne de commande transportee dans la commande et l'evenement de creation.
 * La remise (discount) est exprimee en pourcentage (0 a 100).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderLinePayload {
    private String productId;
    private int quantity;
    private double unitPrice;
    private double discount;
}
