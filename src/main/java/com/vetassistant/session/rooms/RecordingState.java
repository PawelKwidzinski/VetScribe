package com.vetassistant.session.rooms;

/** Volatile recording lifecycle states. */
public enum RecordingState {
    RECORDING,
    ENDED,
    CANCELLED,
    AWAITING_APPROVAL,
    APPROVED,
    PURGED
}
