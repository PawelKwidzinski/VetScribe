package com.vetassistant.session.rooms;

import java.util.Objects;
import java.util.UUID;

/** Explicit safe-takeover request; no account or authentication state is involved. */
public record LeaseTakeoverRequest(UUID holderTabToken, UUID leaseToken, boolean confirm) {
    public LeaseTakeoverRequest {
        Objects.requireNonNull(holderTabToken, "holderTabToken");
    }

    public LeaseTakeoverRequest(UUID holderTabToken, UUID leaseToken) {
        this(holderTabToken, leaseToken, true);
    }
}
