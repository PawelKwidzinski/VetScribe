package com.vetassistant.session.rooms;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;
import org.springframework.stereotype.Component;

/** Volatile, independent context records for Gabinet rooms 1–3. */
@Component
public class RoomContextRegistry {
    private final ConcurrentHashMap<Integer, RoomContext> contexts = new ConcurrentHashMap<>();

    public RoomContextRegistry() {
        for (int roomId = 1; roomId <= 3; roomId++) {
            contexts.put(roomId, new RoomContext(roomId, null, null, null, false));
        }
    }

    public RoomContext get(int roomId) {
        validateRoomId(roomId);
        return contexts.get(roomId);
    }

    public List<RoomContext> getAll() {
        return List.of(get(1), get(2), get(3));
    }

    /** Updates one room atomically without replacing any of its other state. */
    public RoomContext update(int roomId, UnaryOperator<RoomContext> update) {
        validateRoomId(roomId);
        Objects.requireNonNull(update, "update");
        contexts.compute(
                roomId,
                (ignored, current) -> {
                    RoomContext next = update.apply(current);
                    return Objects.requireNonNull(next, "updated room context");
                });
        return get(roomId);
    }

    public static void validateRoomId(int roomId) {
        if (roomId < 1 || roomId > 3) {
            throw new RoomNotFoundException(roomId);
        }
    }
}
