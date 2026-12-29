package com.vetassistant.consent;

import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionNotFoundException;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Consent registration endpoint. */
@RestController
public class ConsentController {
    private final ConsentService consentService;

    public ConsentController(ConsentService consentService) {
        this.consentService = consentService;
    }

    @PostMapping("/api/sessions/{sessionId}/consent")
    public Session register(
            @PathVariable UUID sessionId, @RequestBody ConsentRegistrationRequest request) {
        return consentService.register(sessionId, request);
    }

    @PostMapping("/api/sessions/{sessionId}/consent/revoke")
    public ConsentRevokeResult revoke(@PathVariable UUID sessionId) {
        return consentService.revoke(sessionId);
    }

    @ExceptionHandler(ConsentClauseInvalidException.class)
    public ResponseEntity<Map<String, String>> invalidClause(
            ConsentClauseInvalidException exception) {
        return ResponseEntity.badRequest()
                .body(Map.of("error", "CONSENT_CLAUSE_INVALID", "message", exception.getMessage()));
    }

    @ExceptionHandler(SessionNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(SessionNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "SESSION_NOT_FOUND", "message", exception.getMessage()));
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
