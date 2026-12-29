package com.vetassistant.audioingest;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.BinaryWebSocketHandler;

/** Refuses owner audio until the consent pipeline is implemented. */
@Component
public class AudioWebSocketHandler extends BinaryWebSocketHandler {
    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message)
            throws Exception {
        session.close(new CloseStatus(4403, "Consent required"));
    }
}
