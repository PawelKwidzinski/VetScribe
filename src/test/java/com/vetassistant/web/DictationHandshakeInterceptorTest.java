package com.vetassistant.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vetassistant.asrorchestration.DictationSection;
import com.vetassistant.notegeneration.SoapDraftRepository;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.socket.WebSocketHandler;

class DictationHandshakeInterceptorTest {
    private SessionRepository sessions;
    private ServerHttpRequest request;
    private ServerHttpResponse response;
    private WebSocketHandler handler;
    private DictationHandshakeInterceptor interceptor;
    private ByteArrayOutputStream body;
    private UUID sessionId;

    @BeforeEach
    void setUp() throws Exception {
        sessions = Mockito.mock(SessionRepository.class);
        request = Mockito.mock(ServerHttpRequest.class);
        response = Mockito.mock(ServerHttpResponse.class);
        handler = Mockito.mock(WebSocketHandler.class);
        body = new ByteArrayOutputStream();
        when(response.getHeaders()).thenReturn(new HttpHeaders());
        when(response.getBody()).thenReturn(body);
        interceptor = new DictationHandshakeInterceptor(sessions, new SoapDraftRepository());
        sessionId = UUID.randomUUID();
    }

    @Test
    void shouldAllowValidDictationHandshake() throws Exception {
        when(request.getURI())
                .thenReturn(
                        URI.create(
                                "ws://localhost/ws/dictation?sessionId="
                                        + sessionId
                                        + "&section=S"));
        when(sessions.findById(sessionId)).thenReturn(Optional.of(session(false)));
        Map<String, Object> attributes = new HashMap<>();

        boolean allowed = interceptor.beforeHandshake(request, response, handler, attributes);

        assertThat(allowed).isTrue();
        assertThat(attributes.get("sessionId")).isEqualTo(sessionId);
        assertThat(attributes.get("section")).isEqualTo(DictationSection.S);
    }

    @Test
    void shouldRejectApprovedHandshakeWithForbidden() throws Exception {
        when(request.getURI())
                .thenReturn(
                        URI.create(
                                "ws://localhost/ws/dictation?sessionId="
                                        + sessionId
                                        + "&section=S"));
        when(sessions.findById(sessionId)).thenReturn(Optional.of(session(true)));

        boolean allowed = interceptor.beforeHandshake(request, response, handler, new HashMap<>());

        assertThat(allowed).isFalse();
        verify(response).setStatusCode(HttpStatus.FORBIDDEN);
        assertThat(body.toString()).contains("SOAP_APPROVED_LOCKED");
    }

    @Test
    void shouldRejectInvalidSection() throws Exception {
        when(request.getURI())
                .thenReturn(
                        URI.create(
                                "ws://localhost/ws/dictation?sessionId="
                                        + sessionId
                                        + "&section=X"));

        boolean allowed = interceptor.beforeHandshake(request, response, handler, new HashMap<>());

        assertThat(allowed).isFalse();
        verify(response).setStatusCode(HttpStatus.BAD_REQUEST);
        assertThat(body.toString()).contains("DICTATION_INVALID");
    }

    private Session session(boolean approved) {
        return new Session(
                sessionId,
                1,
                Species.Dog,
                ConsentState.CONSENT_GRANTED,
                "v1.3",
                Instant.now(),
                false,
                true,
                approved ? RecordingState.APPROVED : RecordingState.ENDED,
                null,
                Instant.now(),
                null,
                approved);
    }
}
