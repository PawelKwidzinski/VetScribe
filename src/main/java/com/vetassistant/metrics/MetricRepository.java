package com.vetassistant.metrics;

import com.vetassistant.session.rooms.SessionBufferRegistry;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Volatile metric storage with session-scoped purge callbacks. */
public final class MetricRepository {
    private final Map<UUID, List<ClinicalMetric>> sessions = new ConcurrentHashMap<>();
    private final Map<UUID, ClinicalMetric> byId = new ConcurrentHashMap<>();
    private final SessionBufferRegistry bufferRegistry;
    private final java.util.Set<UUID> registered =
            java.util.concurrent.ConcurrentHashMap.newKeySet();

    public MetricRepository() {
        this(null);
    }

    public MetricRepository(SessionBufferRegistry bufferRegistry) {
        this.bufferRegistry = bufferRegistry;
    }

    public ClinicalMetric save(ClinicalMetric metric) {
        List<ClinicalMetric> metrics =
                sessions.computeIfAbsent(
                        metric.sessionId(), ignored -> new CopyOnWriteArrayList<>());
        synchronized (metrics) {
            boolean replaced = false;
            for (int i = 0; i < metrics.size(); i++) {
                if (metrics.get(i).canonicalName().equals(metric.canonicalName())) {
                    metrics.set(i, metric);
                    replaced = true;
                    break;
                }
            }
            if (!replaced) {
                metrics.add(metric);
            }
        }
        byId.put(metric.metricId(), metric);
        registerForPurge(metric.sessionId());
        return metric;
    }

    public List<ClinicalMetric> findBySessionId(UUID sessionId) {
        return List.copyOf(sessions.getOrDefault(sessionId, List.of()));
    }

    public ClinicalMetric findBySessionIdAndCanonicalName(UUID sessionId, String canonicalName) {
        return findBySessionId(sessionId).stream()
                .filter(metric -> metric.canonicalName().equals(canonicalName))
                .findFirst()
                .orElse(null);
    }

    public java.util.Optional<ClinicalMetric> findById(UUID metricId) {
        return java.util.Optional.ofNullable(byId.get(metricId));
    }

    public void clearSession(UUID sessionId) {
        List<ClinicalMetric> removed = sessions.remove(sessionId);
        if (removed != null) {
            removed.forEach(metric -> byId.remove(metric.metricId()));
        }
        registered.remove(sessionId);
    }

    public void clear() {
        sessions.clear();
        byId.clear();
        registered.clear();
    }

    private void registerForPurge(UUID sessionId) {
        if (bufferRegistry != null && registered.add(sessionId)) {
            bufferRegistry.register(sessionId, () -> clearSession(sessionId));
        }
    }
}
