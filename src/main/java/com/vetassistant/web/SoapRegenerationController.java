package com.vetassistant.web;

import com.vetassistant.asrorchestration.AsrSidecarException;
import com.vetassistant.notegeneration.ClinicianNoteNoTranscriptException;
import com.vetassistant.notegeneration.LlamaSidecarException;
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
                                "code",
                                "CLINICIAN_NOTE_NO_TRANSCRIPT",
                                "error",
                                "CLINICIAN_NOTE_NO_TRANSCRIPT",
                                "message",
                                exception.getMessage()));
    }

    @ExceptionHandler(SoapApprovedLockedException.class)
    public ResponseEntity<Map<String, String>> approvedLocked(
            SoapApprovedLockedException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(
                        Map.of(
                                "code", "SOAP_APPROVED_LOCKED",
                                "error", "SOAP_APPROVED_LOCKED",
                                "message", exception.getMessage()));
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
                .body(Map.of("code", code, "error", code, "message", message));
    }

    @ExceptionHandler(SessionNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(SessionNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(
                        Map.of(
                                "code", "SESSION_NOT_FOUND",
                                "error", "SESSION_NOT_FOUND",
                                "message", exception.getMessage()));
    }
}
