package com.vetassistant.notegeneration;

import com.vetassistant.session.rooms.RoomContextRegistry;
import java.util.Objects;
import java.util.function.Supplier;

/** Request-scoped room hint used when an existing synthesis service owns the coordinator. */
public final class RoomSynthesisContext {
    private static final ThreadLocal<Integer> CURRENT_ROOM = new ThreadLocal<>();

    private RoomSynthesisContext() {}

    public static <T> T execute(int roomId, Supplier<T> action) {
        RoomContextRegistry.validateRoomId(roomId);
        Objects.requireNonNull(action, "action");
        Integer previous = CURRENT_ROOM.get();
        CURRENT_ROOM.set(roomId);
        try {
            return action.get();
        } finally {
            if (previous == null) {
                CURRENT_ROOM.remove();
            } else {
                CURRENT_ROOM.set(previous);
            }
        }
    }

    static Integer currentRoom() {
        return CURRENT_ROOM.get();
    }
}
