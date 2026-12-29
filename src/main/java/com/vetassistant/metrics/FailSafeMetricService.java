package com.vetassistant.metrics;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.asrorchestration.TranscriptSegment;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionNotFoundException;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Coordinates deterministic extraction, fail-safe edits, and volatile persistence. */
public final class FailSafeMetricService {
    private final MetricExtractionService extractionService;
    private final MetricRepository repository;
    private final SessionRepository sessionRepository;
    private final AsrTranscriptStore transcriptStore;

    public FailSafeMetricService(
            MetricExtractionService extractionService, MetricRepository repository) {
        this(extractionService, repository, null, null);
    }

    public FailSafeMetricService(
            MetricExtractionService extractionService,
            MetricRepository repository,
            SessionRepository sessionRepository,
            AsrTranscriptStore transcriptStore) {
        this.extractionService = Objects.requireNonNull(extractionService, "extractionService");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.sessionRepository = sessionRepository;
        this.transcriptStore = transcriptStore;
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

    public List<ClinicalMetric> getMetrics(UUID sessionId) {
        if (sessionRepository != null && repository.findBySessionId(sessionId).isEmpty()) {
            Session session = getSession(sessionId);
            if (transcriptStore != null) {
                return extractAndStore(
                        sessionId, session.species(), transcriptStore.findBySessionId(sessionId));
            }
        }
        return repository.findBySessionId(sessionId);
    }

    public ClinicalMetric addCustomMetric(
            UUID sessionId, String canonicalName, String valueText, String unit) {
        ensureNotApproved(sessionId);
        if (canonicalName == null
                || canonicalName.isBlank()
                || valueText == null
                || valueText.isBlank()) {
            throw new IllegalArgumentException("Custom metric name and value are required");
        }
        BigDecimal numeric = null;
        java.util.regex.Matcher matcher =
                java.util.regex.Pattern.compile("(\\d+(?:[,.]\\d+)?)").matcher(valueText);
        if (matcher.find()) {
            numeric = new BigDecimal(matcher.group(1).replace(',', '.'));
        }
        return repository.save(
                new ClinicalMetric(
                        UUID.randomUUID(),
                        sessionId,
                        canonicalName.trim(),
                        null,
                        valueText.trim(),
                        numeric,
                        unit == null ? "" : unit,
                        MetricStatus.VALID,
                        false,
                        false,
                        null,
                        MetricSource.CUSTOM,
                        false,
                        true,
                        "custom parameter"));
    }

    public ClinicalMetric correctMetric(UUID sessionId, UUID metricId, String valueText) {
        ensureNotApproved(sessionId);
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

    private void ensureNotApproved(UUID sessionId) {
        if (sessionRepository != null && getSession(sessionId).isApproved()) {
            throw new MetricApprovedLockedException("SOAP_APPROVED_LOCKED");
        }
    }

    private Session getSession(UUID sessionId) {
        return sessionRepository
                .findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException("Session not found: " + sessionId));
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
