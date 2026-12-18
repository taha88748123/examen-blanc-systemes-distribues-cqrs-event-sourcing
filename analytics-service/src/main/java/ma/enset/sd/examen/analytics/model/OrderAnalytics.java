package ma.enset.sd.examen.analytics.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Resultat d'analytics publie sur le topic "order-analytics" :
 * nombre de commandes, montant total et quantite totale sur une fenetre de 5 secondes.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderAnalytics {
    private String key;
    private long count;
    private double totalAmount;
    private int totalQuantity;
    private long windowStart;
    private long windowEnd;
    private long computedAt;
}
