package com.vetassistant.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vetassistant.asrorchestration.AsrSidecarException;
import com.vetassistant.asrorchestration.DictationSection;
import com.vetassistant.asrorchestration.TranscriptSegment;
import com.vetassistant.notegeneration.DictationService;
import com.vetassistant.notegeneration.SoapApprovedLockedException;
import com.vetassistant.session.rooms.SpeakerRole;
import com.vetassistant.session.rooms.WebSocketSessionRegistry;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

class DictationWebSocketHandlerTest {
    private DictationService service;
    private WebSocketSession socket;
    private DictationWebSocketHandler handler;
    private UUID sessionId;

    @BeforeEach
    void setUp() {
        service = Mockito.mock(DictationService.class);
        socket = Mockito.mock(WebSocketSession.class);
        sessionId = UUID.randomUUID();
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("sessionId", sessionId);
        attributes.put("section", DictationSection.S);
        when(socket.getAttributes()).thenReturn(attributes);
        handler =
                new DictationWebSocketHandler(
                        service,
                        Mockito.mock(com.vetassistant.session.rooms.SessionRepository.class),
                        Mockito.mock(WebSocketSessionRegistry.class));
    }

    @Test
    void shouldTranscribeBinaryDictationAndReturnTranscript() throws Exception {
        TranscriptSegment segment =
                new TranscriptSegment(
                        UUID.randomUUID(),
                        sessionId,
                        1,
                        0,
                        "dictated text",
                        0,
                        100,
                        SpeakerRole.CLINICIAN,
                        true);
        when(service.transcribe(eq(sessionId), eq(DictationSection.S), any())).thenReturn(segment);

        handler.handleBinaryMessage(socket, new BinaryMessage(new byte[12]));

        verify(service).transcribe(eq(sessionId), eq(DictationSection.S), any());
        verify(socket)
                .sendMessage(
                        org.mockito.ArgumentMatchers.argThat(message ->
                                message.getPayload().toString().contains("dictated text")));
        verify(socket, never()).close(any(CloseStatus.class));
    }

    @Test
    void shouldReturnApprovedLock() throws Exception {
        when(service.transcribe(eq(sessionId), eq(DictationSection.S), any()))
                .thenThrow(new SoapApprovedLockedException("SOAP_APPROVED_LOCKED"));

        handler.handleBinaryMessage(socket, new BinaryMessage(new byte[12]));

        verify(socket)
                .sendMessage(
                        org.mockito.ArgumentMatchers.argThat(message -> {
                            String payload = message.getPayload().toString();
                            return payload.contains("SOAP_APPROVED_LOCKED")
                                    && payload.contains("\"status\":403");
                        }));
        ArgumentCaptor<CloseStatus> closeStatus = ArgumentCaptor.forClass(CloseStatus.class);
        verify(socket).close(closeStatus.capture());
        assertThat(closeStatus.getValue().getCode()).isEqualTo(4403);
    }

    @Test
    void shouldReturnTimeoutWithoutLosingClip() throws Exception {
        when(service.transcribe(eq(sessionId), eq(DictationSection.S), any()))
                .thenThrow(new AsrSidecarException("timeout", true, null));

        handler.handleBinaryMessage(socket, new BinaryMessage(new byte[12]));

        verify(socket)
                .sendMessage(
                        org.mockito.ArgumentMatchers.argThat(message -> {
                            String payload = message.getPayload().toString();
                            return payload.contains("ASR_TIMEOUT")
                                    && payload.contains("\"status\":504");
                        }));
        ArgumentCaptor<CloseStatus> closeStatus = ArgumentCaptor.forClass(CloseStatus.class);
        verify(socket).close(closeStatus.capture());
        assertThat(closeStatus.getValue().getCode()).isEqualTo(1013);
    }
}
