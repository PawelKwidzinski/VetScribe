package com.vetassistant.web;

import com.vetassistant.asrorchestration.AsrSidecarException;
import com.vetassistant.asrorchestration.DictationSection;
import com.vetassistant.asrorchestration.TranscriptSegment;
import com.vetassistant.notegeneration.DictationService;
import com.vetassistant.notegeneration.SoapApprovedLockedException;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.WebSocketSessionRegistry;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.BinaryWebSocketHandler;
import tools.jackson.databind.json.JsonMapper;

/** Secure binary dictation transport with volatile transcription and explicit error responses. */
@Component
public class DictationWebSocketHandler extends BinaryWebSocketHandler {
    private final DictationService service;
    private final SessionRepository sessionRepository;
    private final WebSocketSessionRegistry webSocketRegistry;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    public DictationWebSocketHandler(
            DictationService service,
            SessionRepository sessionRepository,
            WebSocketSessionRegistry webSocketRegistry) {
        this.service = service;
        this.sessionRepository = sessionRepository;
        this.webSocketRegistry = webSocketRegistry;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        if (session.getAttributes().get("sessionId") instanceof UUID sessionId
                && sessionRepository.findById(sessionId).isPresent()) {
            webSocketRegistry.register(sessionId, session);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        if (session.getAttributes().get("sessionId") instanceof UUID sessionId) {
            webSocketRegistry.unregister(sessionId, session);
        }
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) {
        try {
            if (!(session.getAttributes().get("sessionId") instanceof UUID sessionId)
                    || !(session.getAttributes().get("section")
                            instanceof DictationSection section)) {
                sendError(session, 400, "DICTATION_INVALID");
                return;
            }
            TranscriptSegment segment =
                    service.transcribe(sessionId, section, message.getPayload());
            if (segment == null) {
                sendText(session, Map.of("text", ""));
                return;
            }
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("sessionId", sessionId.toString());
            body.put("section", section.name());
            body.put("segmentId", segment.segmentId().toString());
            body.put("text", segment.text());
            sendText(session, body);
        } catch (SoapApprovedLockedException exception) {
            sendError(session, 403, "SOAP_APPROVED_LOCKED");
        } catch (AsrSidecarException exception) {
            sendError(session, exception.isTimeout() ? 504 : 503, exception.code());
        } catch (IllegalArgumentException exception) {
            sendError(session, 400, "DICTATION_INVALID");
        } catch (Exception exception) {
            sendError(session, 503, "ASR_SIDECAR_ERROR");
        }
    }

    private void sendText(WebSocketSession session, Map<String, Object> body) throws IOException {
        session.sendMessage(new TextMessage(jsonMapper.writeValueAsString(body)));
    }

    private void sendError(WebSocketSession session, int status, String code) {
        try {
            sendText(session, Map.of("code", code, "status", status));
        } catch (IOException ignored) {
            // The socket may already be closing; the error status is still deterministic.
        }
        int closeCode =
                switch (status) {
                    case 403 -> 4403;
                    case 400 -> 1008;
                    case 504 -> 1013;
                    default -> 1011;
                };
        try {
            session.close(new CloseStatus(closeCode, code));
        } catch (IOException ignored) {
            // The socket is already closed.
        }
    }
}
