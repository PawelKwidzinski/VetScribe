package com.vetassistant.web;

import com.vetassistant.metrics.ClinicalMetric;
import com.vetassistant.metrics.ClinicalMetricList;
import com.vetassistant.metrics.CustomMetricRequest;
import com.vetassistant.metrics.FailSafeMetricService;
import com.vetassistant.metrics.MetricApprovedLockedException;
import com.vetassistant.metrics.MetricEditRequest;
import com.vetassistant.metrics.MetricNotFoundException;
import com.vetassistant.session.rooms.SessionNotFoundException;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Volatile metrics read, manual correction, and custom parameter endpoints. */
@RestController
public class MetricsController {
    private final FailSafeMetricService service;

    public MetricsController(FailSafeMetricService service) {
        this.service = service;
    }

    @GetMapping("/api/sessions/{sessionId}/metrics")
    public ClinicalMetricList getMetrics(@PathVariable UUID sessionId) {
        return new ClinicalMetricList(service.getMetrics(sessionId));
    }

    @PutMapping("/api/sessions/{sessionId}/metrics/{metricId}")
    public ClinicalMetric correctMetric(
            @PathVariable UUID sessionId,
            @PathVariable UUID metricId,
            @RequestBody MetricEditRequest request) {
        return service.correctMetric(sessionId, metricId, request.valueText());
    }

    @PostMapping("/api/sessions/{sessionId}/metrics/custom")
    @ResponseStatus(HttpStatus.CREATED)
    public ClinicalMetric addCustomMetric(
            @PathVariable UUID sessionId, @RequestBody CustomMetricRequest request) {
        return service.addCustomMetric(
                sessionId, request.canonicalName(), request.valueText(), request.unit());
    }

    @ExceptionHandler(MetricApprovedLockedException.class)
    public ResponseEntity<Map<String, String>> approvedLocked(
            MetricApprovedLockedException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(error("SOAP_APPROVED_LOCKED", exception.getMessage()));
    }

    @ExceptionHandler({MetricNotFoundException.class, SessionNotFoundException.class})
    public ResponseEntity<Map<String, String>> notFound(RuntimeException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(error("METRIC_NOT_FOUND", exception.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(error("METRIC_VALUE_INVALID", exception.getMessage()));
    }

    private Map<String, String> error(String code, String message) {
        return Map.of("code", code, "error", code, "message", message);
    }
}
