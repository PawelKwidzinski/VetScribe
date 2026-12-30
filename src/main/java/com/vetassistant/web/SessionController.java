package com.vetassistant.web;

import com.vetassistant.asrorchestration.AsrRecordingConsumer;
import com.vetassistant.asrorchestration.AsrSidecarException;
import com.vetassistant.notegeneration.LlamaSidecarException;
import com.vetassistant.notegeneration.RecordingEndOrchestrator;
import com.vetassistant.session.rooms.ConsentRequiredException;
import com.vetassistant.session.rooms.CreateSessionRequest;
import com.vetassistant.session.rooms.RecordingLifecycleService;
import com.vetassistant.session.rooms.RoomLockedException;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionNotFoundException;
import com.vetassistant.session.rooms.SessionService;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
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
    private final RecordingEndOrchestrator recordingEndOrchestrator;
    private final AsrRecordingConsumer recordingConsumer;

    public SessionController(
            SessionService sessionService, RecordingLifecycleService lifecycleService) {
        this(sessionService, lifecycleService, null, null);
    }

    public SessionController(
            SessionService sessionService,
            RecordingLifecycleService lifecycleService,
            RecordingEndOrchestrator recordingEndOrchestrator) {
        this(sessionService, lifecycleService, recordingEndOrchestrator, null);
    }

    @Autowired
    public SessionController(
            SessionService sessionService,
            RecordingLifecycleService lifecycleService,
            RecordingEndOrchestrator recordingEndOrchestrator,
            AsrRecordingConsumer recordingConsumer) {
        this.sessionService = sessionService;
        this.lifecycleService = lifecycleService;
        this.recordingEndOrchestrator = recordingEndOrchestrator;
        this.recordingConsumer = recordingConsumer;
    }

    @PostMapping("/api/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public Session create(@RequestBody CreateSessionRequest request) {
        return sessionService.create(request);
    }

    @GetMapping("/api/sessions/{sessionId}")
    public Session get(@PathVariable UUID sessionId) {
        return sessionService.get(sessionId);
    }

    @PostMapping("/api/sessions/{sessionId}/recording/start")
    public Session startRecording(@PathVariable UUID sessionId) {
        Session session = sessionService.startRecording(sessionId);
        if (recordingConsumer != null) {
            recordingConsumer.start(sessionId, session.roomId());
        }
        return session;
    }

    @PostMapping("/api/sessions/{sessionId}/recording/end")
    public Object endRecording(@PathVariable UUID sessionId) {
        if (recordingEndOrchestrator != null) {
            return recordingEndOrchestrator.endRecording(sessionId);
        }
        return lifecycleService.endRecording(sessionId);
    }

    @PostMapping("/api/sessions/{sessionId}/recording/cancel")
    public Session cancelRecording(@PathVariable UUID sessionId) {
        if (recordingConsumer != null) {
            recordingConsumer.stop(sessionId);
        }
        return lifecycleService.cancelRecording(sessionId);
    }

    @ExceptionHandler(RoomLockedException.class)
    public ResponseEntity<Map<String, Object>> roomLocked(RoomLockedException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(
                        Map.of(
                                "error", "ROOM_LOCKED",
                                "message", "Room is locked by another anonymous tab",
                                "lockBannerVisible", true));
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

    @ExceptionHandler(AsrSidecarException.class)
    public ResponseEntity<Map<String, String>> asrSidecar(AsrSidecarException exception) {
        return sidecarError(exception.code(), exception.getMessage(), exception.isTimeout());
    }

    @ExceptionHandler(LlamaSidecarException.class)
    public ResponseEntity<Map<String, String>> llamaSidecar(LlamaSidecarException exception) {
        return sidecarError(exception.code(), exception.getMessage(), exception.isTimeout());
    }

    private ResponseEntity<Map<String, String>> sidecarError(
            String code, String message, boolean timeout) {
        return ResponseEntity.status(
                        timeout ? HttpStatus.GATEWAY_TIMEOUT : HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("error", code, "message", message));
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
