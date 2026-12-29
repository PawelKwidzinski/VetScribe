package com.vetassistant.audioingest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import com.vetassistant.session.rooms.WebSocketSessionRegistry;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

class AudioWebSocketHandlerTest {
    @Test
    void shouldRefuseBinaryAudioWithoutConsent() throws Exception {
        // AC-4: audio frames without consent are refused with close code 4403.
        UUID sessionId = UUID.randomUUID();
        SessionRepository repository = mock(SessionRepository.class);
        when(repository.findById(sessionId))
                .thenReturn(
                        Optional.of(
                                session(
                                        sessionId,
                                        ConsentState.AWAITING_CONSENT,
                                        RecordingState.ENDED)));
        WebSocketSession webSocket = webSocket(sessionId);
        AudioWebSocketHandler handler =
                new AudioWebSocketHandler(
                        repository,
                        mock(WebSocketSessionRegistry.class),
                        mock(AudioIngestService.class));

        handler.handleBinaryMessage(webSocket, new BinaryMessage(new byte[] {1}));

        ArgumentCaptor<CloseStatus> closeStatus = ArgumentCaptor.forClass(CloseStatus.class);
        verify(webSocket).close(closeStatus.capture());
        assertThat(closeStatus.getValue().getCode()).isEqualTo(4403);
    }

    @Test
    void shouldAllowBinaryAudioWhenConsentAndRecordingAreActive() throws Exception {
        UUID sessionId = UUID.randomUUID();
        SessionRepository repository = mock(SessionRepository.class);
        when(repository.findById(sessionId))
                .thenReturn(
                        Optional.of(
                                session(
                                        sessionId,
                                        ConsentState.CONSENT_GRANTED,
                                        RecordingState.RECORDING)));
        WebSocketSession webSocket = webSocket(sessionId);
        AudioIngestService ingestService = mock(AudioIngestService.class);
        AudioWebSocketHandler handler =
                new AudioWebSocketHandler(
                        repository, mock(WebSocketSessionRegistry.class), ingestService);

        handler.handleBinaryMessage(webSocket, new BinaryMessage(new byte[] {1}));

        verify(webSocket, never()).close(any(CloseStatus.class));
        verify(ingestService)
                .ingest(
                        org.mockito.ArgumentMatchers.eq(sessionId),
                        org.mockito.ArgumentMatchers.any());
    }

    private static WebSocketSession webSocket(UUID sessionId) {
        WebSocketSession webSocket = mock(WebSocketSession.class);
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("sessionId", sessionId);
        when(webSocket.getAttributes()).thenReturn(attributes);
        return webSocket;
    }

    private static Session session(
            UUID sessionId, ConsentState consentState, RecordingState recordingState) {
        return new Session(
                sessionId,
                1,
                Species.Dog,
                consentState,
                "v1.3",
                null,
                false,
                null,
                recordingState,
                null,
                null,
                null,
                false);
    }
}
