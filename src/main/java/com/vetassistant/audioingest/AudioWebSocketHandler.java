package com.vetassistant.audioingest;

import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.WebSocketSessionRegistry;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.BinaryWebSocketHandler;

/** Enforces consent and recording state before accepting owner audio. */
@Component
public class AudioWebSocketHandler extends BinaryWebSocketHandler {
    private final SessionRepository sessionRepository;
    private final WebSocketSessionRegistry webSocketRegistry;
    private final AudioIngestService audioIngestService;

    public AudioWebSocketHandler(
            SessionRepository sessionRepository,
            WebSocketSessionRegistry webSocketRegistry,
            AudioIngestService audioIngestService) {
        this.sessionRepository = sessionRepository;
        this.webSocketRegistry = webSocketRegistry;
        this.audioIngestService = audioIngestService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String query = session.getUri() == null ? null : session.getUri().getQuery();
        if (query != null) {
            for (String parameter : query.split("&")) {
                if (parameter.startsWith("sessionId=")) {
                    try {
                        UUID sessionId = UUID.fromString(parameter.substring(10));
                        session.getAttributes().put("sessionId", sessionId);
                        webSocketRegistry.register(sessionId, session);
                    } catch (IllegalArgumentException ignored) {
                        session.close(new CloseStatus(4403, "Consent required"));
                    }
                }
            }
        }
        if (!session.getAttributes().containsKey("sessionId")) {
            session.close(new CloseStatus(4403, "Consent required"));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Object sessionId = session.getAttributes().get("sessionId");
        if (sessionId instanceof UUID uuid) {
            webSocketRegistry.unregister(uuid, session);
        }
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message)
            throws Exception {
        Object sessionId = session.getAttributes().get("sessionId");
        if (sessionId instanceof UUID uuid) {
            Optional<Session> current = sessionRepository.findById(uuid);
            if (current.isPresent()
                    && current.get().consentState() == ConsentState.CONSENT_GRANTED
                    && current.get().recordingState() == RecordingState.RECORDING) {
                audioIngestService.ingest(uuid, message.getPayload());
                return;
            }
        }
        session.close(new CloseStatus(4403, "Consent required"));
    }
}
