package com.vetassistant.session.rooms;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Volatile single-tab lease; no accounts or authentication state is stored. */
public record TabLease(
        UUID leaseId,
        int roomId,
        UUID leaseToken,
        UUID holderTabToken,
        boolean locked,
        boolean lockBannerVisible,
        Instant createdAt) {
    public TabLease {
        Objects.requireNonNull(leaseId, "leaseId");
        Objects.requireNonNull(leaseToken, "leaseToken");
        Objects.requireNonNull(holderTabToken, "holderTabToken");
        Objects.requireNonNull(createdAt, "createdAt");
        if (roomId < 1 || roomId > 3) {
            throw new IllegalArgumentException("roomId must be between 1 and 3");
        }
    }
}
