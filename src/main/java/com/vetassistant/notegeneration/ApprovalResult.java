package com.vetassistant.notegeneration;

import java.time.Instant;
import java.util.UUID;

/** Technical result of clinician approval and volatile-buffer cleanup. */
public record ApprovalResult(
        UUID sessionId,
        boolean approved,
        Instant approvedTimestamp,
        long purgeLatencyMs,
        String purgeStatus,
        boolean approvedSnapshotReady) {}
