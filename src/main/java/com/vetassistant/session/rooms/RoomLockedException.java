package com.vetassistant.session.rooms;

/** A conflicting tab attempted to acquire, take over, or release a locked room. */
public class RoomLockedException extends RuntimeException {
    private final TabLease lease;

    public RoomLockedException(TabLease lease) {
        super("ROOM_LOCKED");
        this.lease = lease;
    }

    public TabLease lease() {
        return lease;
    }
}
