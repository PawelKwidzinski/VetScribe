package com.vetassistant.notegeneration;

import java.util.UUID;

/** Raised when an approved export snapshot is absent or already consumed. */
public class ExportSnapshotNotFoundException extends RuntimeException {
    public ExportSnapshotNotFoundException(UUID sessionId) {
        super("EXPORT_SNAPSHOT_NOT_FOUND: " + sessionId);
    }
}
