package com.vetassistant.session.rooms;

import java.util.Objects;
import java.util.UUID;

/** Anonymous tab capabilities supplied when acquiring a room lease. */
public record AcquireLeaseRequest(UUID holderTabToken, UUID leaseToken) {
    public AcquireLeaseRequest {
        Objects.requireNonNull(holderTabToken, "holderTabToken");
    }

    public AcquireLeaseRequest(UUID holderTabToken) {
        this(holderTabToken, null);
    }
}
