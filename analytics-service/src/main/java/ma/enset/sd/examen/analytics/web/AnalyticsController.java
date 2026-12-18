package ma.enset.sd.examen.analytics.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.enset.sd.examen.analytics.model.AnalyticsSummaryDTO;
import ma.enset.sd.examen.analytics.model.OrderAnalytics;
import ma.enset.sd.examen.analytics.service.AnalyticsStore;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * API REST + SSE du Real Time Data Analytics.
 * Endpoints publics (accessible depuis la Gateway sans JWT pour le dashboard temps reel).
 */
@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
@Tag(name = "Analytics - Temps reel", description = "Resultats Kafka Streams : nombre et total des commandes sur une fenetre de 5 secondes")
public class AnalyticsController {

    private final AnalyticsStore analyticsStore;

    @GetMapping("/latest")
    @Operation(summary = "Dernieres fenetres de 5 secondes (les plus recentes d'abord)")
    public List<OrderAnalytics> getLatest(@RequestParam(defaultValue = "20") int limit) {
        return analyticsStore.getLatest(Math.min(Math.max(limit, 1), 100));
    }

    @GetMapping("/history")
    @Operation(summary = "Historique chronologique des fenetres de 5 secondes")
    public List<OrderAnalytics> getHistory() {
        return analyticsStore.getHistory();
    }

    @GetMapping("/summary")
    @Operation(summary = "Synthese globale (total commandes, montant total, quantite totale)")
    public AnalyticsSummaryDTO getSummary() {
        return analyticsStore.getSummary();
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Flux SSE temps reel des resultats d'analytics (events 'analytics' et 'summary')")
    public SseEmitter stream() {
        return analyticsStore.subscribe();
    }
}
