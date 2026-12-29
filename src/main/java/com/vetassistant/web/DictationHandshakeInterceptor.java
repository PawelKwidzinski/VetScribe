package com.vetassistant.web;

import com.vetassistant.asrorchestration.DictationSection;
import com.vetassistant.notegeneration.SoapDraft;
import com.vetassistant.notegeneration.SoapDraftRepository;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

/** Validates dictation upgrade requests before accepting the WebSocket connection. */
@Component
public class DictationHandshakeInterceptor implements HandshakeInterceptor {
    private final SessionRepository sessionRepository;
    private final SoapDraftRepository draftRepository;

    public DictationHandshakeInterceptor(
            SessionRepository sessionRepository, SoapDraftRepository draftRepository) {
        this.sessionRepository = sessionRepository;
        this.draftRepository = draftRepository;
    }

    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler handler,
            Map<String, Object> attributes)
            throws Exception {
        UUID sessionId;
        DictationSection section;
        try {
            Map<String, String> query = parseQuery(request.getURI().getQuery());
            sessionId = UUID.fromString(query.get("sessionId"));
            section = DictationSection.fromString(query.get("section"));
        } catch (RuntimeException exception) {
            return reject(response, 400, "DICTATION_INVALID");
        }

        Session session = sessionRepository.findById(sessionId).orElse(null);
        if (session == null) {
            return reject(response, 404, "SESSION_NOT_FOUND");
        }
        if (session.isApproved()
                || draftRepository
                        .findBySessionId(sessionId)
                        .map(SoapDraft::approved)
                        .orElse(false)) {
            return reject(response, 403, "SOAP_APPROVED_LOCKED");
        }
        attributes.put("sessionId", sessionId);
        attributes.put("section", section);
        return true;
    }

    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler handler,
            Exception exception) {
        // No handshake cleanup is required.
    }

    private Map<String, String> parseQuery(String query) {
        Map<String, String> parameters = new HashMap<>();
        if (query == null || query.isBlank()) {
            return parameters;
        }
        for (String parameter : query.split("&")) {
            String[] parts = parameter.split("=", 2);
            if (parts.length == 2) {
                parameters.put(
                        URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
            }
        }
        return parameters;
    }

    private boolean reject(ServerHttpResponse response, int status, String code)
            throws IOException {
        response.setStatusCode(HttpStatus.valueOf(status));
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        response.getBody()
                .write(
                        ("{\"code\":\"" + code + "\",\"status\":" + status + "}")
                                .getBytes(StandardCharsets.UTF_8));
        return false;
    }
}
