package com.vetassistant.session.rooms;

/** Indicates that a takeover or release has no volatile lease to operate on. */
public class RoomLeaseNotFoundException extends RuntimeException {
    public RoomLeaseNotFoundException(int roomId) {
        super("ROOM_LEASE_NOT_FOUND: " + roomId);
    }
}
