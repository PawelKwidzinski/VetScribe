package com.vetassistant.session.rooms;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

/** Tracks active audio sockets so revocation can close them immediately. */
public class WebSocketSessionRegistry {
    private final ConcurrentHashMap<UUID, Set<WebSocketSession>> sessions =
            new ConcurrentHashMap<>();

    public void register(UUID sessionId, WebSocketSession session) {
        sessions.computeIfAbsent(sessionId, ignored -> ConcurrentHashMap.newKeySet()).add(session);
    }

    public void unregister(UUID sessionId, WebSocketSession session) {
        Set<WebSocketSession> roomSessions = sessions.get(sessionId);
        if (roomSessions != null) {
            roomSessions.remove(session);
            if (roomSessions.isEmpty()) {
                sessions.remove(sessionId, roomSessions);
            }
        }
    }

    public void close(UUID sessionId) {
        close(sessionId, new CloseStatus(4403, "Consent revoked"));
    }

    public void closeNormally(UUID sessionId) {
        close(sessionId, new CloseStatus(1000, "Recording ended"));
    }

    private void close(UUID sessionId, CloseStatus status) {
        Set<WebSocketSession> roomSessions = sessions.remove(sessionId);
        if (roomSessions == null) {
            return;
        }
        for (WebSocketSession session : roomSessions) {
            try {
                session.close(status);
            } catch (IOException ignored) {
                // The socket is already closing; lifecycle cleanup remains deterministic.
            }
        }
    }
}
