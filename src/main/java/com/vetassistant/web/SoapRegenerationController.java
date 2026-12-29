package com.vetassistant.web;

import com.vetassistant.notegeneration.ClinicianNoteNoTranscriptException;
import com.vetassistant.notegeneration.SoapApprovedLockedException;
import com.vetassistant.notegeneration.SoapDraft;
import com.vetassistant.notegeneration.SoapRegenerationService;
import com.vetassistant.session.rooms.SessionNotFoundException;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** SOAP regeneration endpoint with clinician and approval guards. */
@RestController
public class SoapRegenerationController {
    private final SoapRegenerationService regenerationService;

    public SoapRegenerationController(SoapRegenerationService regenerationService) {
        this.regenerationService = regenerationService;
    }

    @PostMapping("/api/sessions/{sessionId}/soap/regenerate")
    public SoapDraft regenerate(@PathVariable UUID sessionId) {
        return regenerationService.regenerate(sessionId);
    }

    @ExceptionHandler(ClinicianNoteNoTranscriptException.class)
    public ResponseEntity<Map<String, String>> noTranscript(
            ClinicianNoteNoTranscriptException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(
                        Map.of(
                                "error",
                                "CLINICIAN_NOTE_NO_TRANSCRIPT",
                                "message",
                                exception.getMessage()));
    }

    @ExceptionHandler(SoapApprovedLockedException.class)
    public ResponseEntity<Map<String, String>> approvedLocked(
            SoapApprovedLockedException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", "SOAP_APPROVED_LOCKED", "message", exception.getMessage()));
    }

    @ExceptionHandler(SessionNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(SessionNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "SESSION_NOT_FOUND", "message", exception.getMessage()));
    }
}
