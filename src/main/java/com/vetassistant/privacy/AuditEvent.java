package com.vetassistant.privacy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Append-only audit evidence containing technical fields only. */
public record AuditEvent(
        UUID eventId,
        Instant timestamp,
        UUID sessionId,
        AuditEventType eventType,
        Integer durationSeconds,
        BigDecimal purgeLatencyMs,
        String status,
        String consentClauseVersion) {
    private static final Set<String> ALLOWED_STATUSES =
            Set.of("SUCCESS", "RAM_PURGED_SUCCESS", "ERROR", "FAILED");

    public AuditEvent {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(timestamp, "timestamp");
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(eventType, "eventType");
        if (!ALLOWED_STATUSES.contains(status)) {
            throw new IllegalArgumentException("Unsafe audit status");
        }
        if (consentClauseVersion != null && !"v1.3".equals(consentClauseVersion)) {
            throw new IllegalArgumentException("Unsupported consent clause version");
        }
        if (durationSeconds != null && durationSeconds < 0) {
            throw new IllegalArgumentException("durationSeconds must not be negative");
        }
        if (purgeLatencyMs != null && purgeLatencyMs.signum() < 0) {
            throw new IllegalArgumentException("purgeLatencyMs must not be negative");
        }
    }

    public static AuditEvent ramPurgedSuccess(UUID sessionId, RamPurgeResult purge) {
        Objects.requireNonNull(purge, "purge");
        return new AuditEvent(
                UUID.randomUUID(),
                Instant.now(),
                sessionId,
                AuditEventType.RAM_PURGED,
                null,
                BigDecimal.valueOf(purge.purgeLatencyMs()),
                "RAM_PURGED_SUCCESS",
                null);
    }
}
