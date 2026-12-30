package com.vetassistant.privacy;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;

/** Writes one anonymized JSON audit event per line through SLF4J. */
public class AuditLogWriter {
    public static final String LOGGER_NAME = "vetassistant.audit";

    private final Logger logger;
    private final List<AuditEvent> events = new CopyOnWriteArrayList<>();

    public AuditLogWriter(Logger logger) {
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public void write(AuditEvent event) {
        Objects.requireNonNull(event, "event");
        events.add(event);
        logger.info(toLogLine(event));
    }

    /** Returns an immutable snapshot; callers cannot mutate the append-only event history. */
    public List<AuditEvent> findAll() {
        return List.copyOf(events);
    }

    /** Returns only technical events belonging to the requested volatile session. */
    public List<AuditEvent> findBySessionId(UUID sessionId) {
        Objects.requireNonNull(sessionId, "sessionId");
        return events.stream().filter(event -> event.sessionId().equals(sessionId)).toList();
    }

    static String toLogLine(AuditEvent event) {
        StringBuilder json = new StringBuilder("{");
        appendString(json, "eventId", event.eventId().toString());
        appendString(json, "timestamp", event.timestamp().toString());
        appendString(json, "sessionId", event.sessionId().toString());
        appendString(json, "eventType", event.eventType().name());
        appendNumber(json, "durationSeconds", event.durationSeconds());
        appendNumber(json, "purgeLatencyMs", event.purgeLatencyMs());
        appendString(json, "status", event.status());
        appendString(json, "consentClauseVersion", event.consentClauseVersion());
        return json.append('}').toString();
    }

    private static void appendString(StringBuilder json, String name, String value) {
        appendSeparator(json);
        json.append('"').append(name).append("\":");
        if (value == null) {
            json.append("null");
        } else {
            json.append('"').append(value).append('"');
        }
    }

    private static void appendNumber(StringBuilder json, String name, Number value) {
        appendSeparator(json);
        json.append('"').append(name).append("\":");
        if (value == null) {
            json.append("null");
        } else {
            json.append(value);
        }
    }

    private static void appendSeparator(StringBuilder json) {
        if (json.length() > 1) {
            json.append(',');
        }
    }
}
