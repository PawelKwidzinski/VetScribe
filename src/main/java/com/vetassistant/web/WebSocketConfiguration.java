package com.vetassistant.web;

import com.vetassistant.audioingest.AudioWebSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/** Registers secure audio and dictation WebSocket transports. */
@Configuration
@EnableWebSocket
public class WebSocketConfiguration implements WebSocketConfigurer {
    private final AudioWebSocketHandler audioWebSocketHandler;
    private final DictationWebSocketHandler dictationWebSocketHandler;
    private final DictationHandshakeInterceptor dictationHandshakeInterceptor;

    public WebSocketConfiguration(
            AudioWebSocketHandler audioWebSocketHandler,
            DictationWebSocketHandler dictationWebSocketHandler,
            DictationHandshakeInterceptor dictationHandshakeInterceptor) {
        this.audioWebSocketHandler = audioWebSocketHandler;
        this.dictationWebSocketHandler = dictationWebSocketHandler;
        this.dictationHandshakeInterceptor = dictationHandshakeInterceptor;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(audioWebSocketHandler, "/ws/audio").setAllowedOriginPatterns("*");
        registry.addHandler(dictationWebSocketHandler, "/ws/dictation")
                .addInterceptors(dictationHandshakeInterceptor)
                .setAllowedOriginPatterns("*");
    }
}
