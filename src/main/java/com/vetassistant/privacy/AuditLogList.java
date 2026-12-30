package com.vetassistant.privacy;

import java.util.List;
import java.util.Objects;

/** A page of append-only, anonymized audit evidence. */
public record AuditLogList(List<AuditEvent> events) {
    public AuditLogList {
        Objects.requireNonNull(events, "events");
        events = List.copyOf(events);
    }
}
