package com.vetassistant.metrics;

import com.vetassistant.asrorchestration.TranscriptSegment;
import com.vetassistant.session.rooms.Species;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Coordinates deterministic extraction, fail-safe edits, and volatile persistence. */
public final class FailSafeMetricService {
    private final MetricExtractionService extractionService;
    private final MetricRepository repository;

    public FailSafeMetricService(
            MetricExtractionService extractionService, MetricRepository repository) {
        this.extractionService = Objects.requireNonNull(extractionService, "extractionService");
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    public List<ClinicalMetric> extractAndStore(
            UUID sessionId, Species species, List<TranscriptSegment> segments) {
        for (ClinicalMetric extracted : extractionService.extract(sessionId, species, segments)) {
            ClinicalMetric existing =
                    repository.findBySessionIdAndCanonicalName(
                            sessionId, extracted.canonicalName());
            if (existing != null && existing.manuallyEdited()) {
                continue;
            }
            if (existing != null) {
                extracted = withMetricId(extracted, existing.metricId());
            }
            repository.save(extracted);
        }
        return repository.findBySessionId(sessionId);
    }

    public ClinicalMetric correctMetric(UUID sessionId, UUID metricId, String valueText) {
        ClinicalMetric existing =
                repository
                        .findById(metricId)
                        .orElseThrow(
                                () -> new MetricNotFoundException("Metric not found: " + metricId));
        if (!existing.sessionId().equals(sessionId)) {
            throw new MetricNotFoundException("Metric does not belong to session: " + sessionId);
        }
        ClinicalMetric edited = extractionService.manualMetric(existing, valueText);
        return repository.save(edited);
    }

    public MetricRepository repository() {
        return repository;
    }

    private ClinicalMetric withMetricId(ClinicalMetric metric, UUID metricId) {
        return new ClinicalMetric(
                metricId,
                metric.sessionId(),
                metric.canonicalName(),
                metric.row(),
                metric.valueText(),
                metric.numericValue(),
                metric.unit(),
                metric.status(),
                metric.amberWarning(),
                metric.manuallyEdited(),
                metric.editMark(),
                metric.source(),
                metric.isCrucial(),
                metric.custom(),
                metric.speciesNormHint());
    }
}
