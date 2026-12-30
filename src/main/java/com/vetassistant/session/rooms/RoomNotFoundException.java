package com.vetassistant.session.rooms;

/** Indicates that a room id is outside the three volatile room contexts. */
public class RoomNotFoundException extends IllegalArgumentException {
    public RoomNotFoundException(int roomId) {
        super("roomId must be between 1 and 3");
    }
}
