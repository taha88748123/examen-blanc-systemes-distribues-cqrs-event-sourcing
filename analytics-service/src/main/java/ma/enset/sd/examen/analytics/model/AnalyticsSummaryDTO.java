package ma.enset.sd.examen.analytics.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Synthese globale calculee a partir des dernieres valeurs de chaque fenetre de 5s.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnalyticsSummaryDTO {
    private long totalOrders;
    private double totalAmount;
    private int totalQuantity;
    private int windowsCount;
    private OrderAnalytics lastWindow;
    private long updatedAt;
}
