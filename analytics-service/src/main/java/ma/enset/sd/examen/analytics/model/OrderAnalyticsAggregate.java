package ma.enset.sd.examen.analytics.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Etat d'agregation (accumulateur) d'une fenetre temporelle de 5 secondes.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderAnalyticsAggregate {
    private long count;
    private double totalAmount;
    private int totalQuantity;

    public static OrderAnalyticsAggregate empty() {
        return new OrderAnalyticsAggregate(0L, 0.0, 0);
    }
}
