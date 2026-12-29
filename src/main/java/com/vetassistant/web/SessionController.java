package com.vetassistant.web;

import com.vetassistant.session.rooms.ConsentRequiredException;
import com.vetassistant.session.rooms.CreateSessionRequest;
import com.vetassistant.session.rooms.RecordingLifecycleService;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionNotFoundException;
import com.vetassistant.session.rooms.SessionService;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Volatile session and recording lifecycle endpoints. */
@RestController
public class SessionController {
    private final SessionService sessionService;
    private final RecordingLifecycleService lifecycleService;

    public SessionController(
            SessionService sessionService, RecordingLifecycleService lifecycleService) {
        this.sessionService = sessionService;
        this.lifecycleService = lifecycleService;
    }

    @PostMapping("/api/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public Session create(@RequestBody CreateSessionRequest request) {
        return sessionService.create(request.roomId(), request.species());
    }

    @GetMapping("/api/sessions/{sessionId}")
    public Session get(@PathVariable UUID sessionId) {
        return sessionService.get(sessionId);
    }

    @PostMapping("/api/sessions/{sessionId}/recording/start")
    public Session startRecording(@PathVariable UUID sessionId) {
        return sessionService.startRecording(sessionId);
    }

    @PostMapping("/api/sessions/{sessionId}/recording/end")
    public Session endRecording(@PathVariable UUID sessionId) {
        return lifecycleService.endRecording(sessionId);
    }

    @PostMapping("/api/sessions/{sessionId}/recording/cancel")
    public Session cancelRecording(@PathVariable UUID sessionId) {
        return lifecycleService.cancelRecording(sessionId);
    }

    @ExceptionHandler(SessionNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(SessionNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "SESSION_NOT_FOUND", "message", exception.getMessage()));
    }

    @ExceptionHandler(ConsentRequiredException.class)
    public ResponseEntity<Map<String, String>> consentRequired(ConsentRequiredException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", "CONSENT_REQUIRED", "message", exception.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> transitionRefused(IllegalStateException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(
                        Map.of(
                                "error",
                                "CONSENT_TRANSITION_REFUSED",
                                "message",
                                exception.getMessage()));
    }
}
