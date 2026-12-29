package com.vetassistant.privacy;

import java.time.Instant;

/** Technical evidence of a completed volatile-memory purge. */
public record RamPurgeResult(long purgeLatencyMs, Instant purgedAt) {
    // Technical evidence only; no clinical payload is retained.
}
