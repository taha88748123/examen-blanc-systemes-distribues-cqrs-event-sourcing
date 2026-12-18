package ma.enset.sd.examen.analytics.service;

import lombok.extern.slf4j.Slf4j;
import ma.enset.sd.examen.analytics.model.AnalyticsSummaryDTO;
import ma.enset.sd.examen.analytics.model.OrderAnalytics;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Stockage en memoire des resultats d'analytics recus du topic "order-analytics"
 * et diffusion temps reel aux clients SSE (tableau de bord Angular).
 */
@Service
@Slf4j
public class AnalyticsStore {

    private static final int MAX_WINDOWS = 100;

    /** Fenetres indexees par windowStart (la derniere valeur emise = compteur cumule de la fenetre). */
    private final Map<Long, OrderAnalytics> windows = new LinkedHashMap<>();

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    public synchronized void add(OrderAnalytics analytics) {
        windows.put(analytics.getWindowStart(), analytics);
        while (windows.size() > MAX_WINDOWS) {
            Long oldest = windows.keySet().iterator().next();
            windows.remove(oldest);
        }
        broadcast(analytics);
    }

    public synchronized List<OrderAnalytics> getLatest(int limit) {
        return windows.values().stream()
                .sorted(Comparator.comparingLong(OrderAnalytics::getWindowStart).reversed())
                .limit(limit)
                .toList();
    }

    public synchronized List<OrderAnalytics> getHistory() {
        return windows.values().stream()
                .sorted(Comparator.comparingLong(OrderAnalytics::getWindowStart))
                .toList();
    }

    public synchronized AnalyticsSummaryDTO getSummary() {
        long totalOrders = 0;
        double totalAmount = 0;
        int totalQuantity = 0;
        OrderAnalytics lastWindow = null;
        for (OrderAnalytics w : windows.values()) {
            totalOrders += w.getCount();
            totalAmount += w.getTotalAmount();
            totalQuantity += w.getTotalQuantity();
            if (lastWindow == null || w.getWindowStart() >= lastWindow.getWindowStart()) {
                lastWindow = w;
            }
        }
        return AnalyticsSummaryDTO.builder()
                .totalOrders(totalOrders)
                .totalAmount(Math.round(totalAmount * 100.0) / 100.0)
                .totalQuantity(totalQuantity)
                .windowsCount(windows.size())
                .lastWindow(lastWindow)
                .updatedAt(System.currentTimeMillis())
                .build();
    }

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(e -> emitters.remove(emitter));

        try {
            emitter.send(SseEmitter.event().name("summary").data(getSummary()));
            for (OrderAnalytics window : getLatest(20)) {
                emitter.send(SseEmitter.event().name("analytics").data(window));
            }
        } catch (IOException | IllegalStateException e) {
            emitters.remove(emitter);
        }
        return emitter;
    }

    private void broadcast(OrderAnalytics analytics) {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name("analytics").data(analytics));
                emitter.send(SseEmitter.event().name("summary").data(getSummary()));
            } catch (IOException | IllegalStateException e) {
                emitters.remove(emitter);
                try {
                    emitter.complete();
                } catch (Exception ignored) {
                    // deja ferme
                }
            }
        }
    }

    public int getEmitterCount() {
        return emitters.size();
    }

    /**
     * Reconstruit la liste apres un eventuel rejeu (utile pour les tests).
     */
    public synchronized List<OrderAnalytics> snapshot() {
        return new ArrayList<>(windows.values());
    }
}
