package com.vetassistant.audioingest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

class AudioWebSocketHandlerTest {
    @Test
    void shouldRefuseBinaryAudioWithoutConsent() throws Exception {
        // AC-4: the secured transport never accepts owner audio before consent.
        WebSocketSession session = mock(WebSocketSession.class);
        AudioWebSocketHandler handler = new AudioWebSocketHandler();

        handler.handleBinaryMessage(session, new BinaryMessage(new byte[] {1}));

        ArgumentCaptor<CloseStatus> closeStatus = ArgumentCaptor.forClass(CloseStatus.class);
        verify(session).close(closeStatus.capture());
        assertThat(closeStatus.getValue().getCode()).isEqualTo(4403);
    }
}
