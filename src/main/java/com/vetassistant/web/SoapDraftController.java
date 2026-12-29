package com.vetassistant.web;

import com.vetassistant.notegeneration.SoapApprovedLockedException;
import com.vetassistant.notegeneration.SoapDraft;
import com.vetassistant.notegeneration.SoapDraftNotFoundException;
import com.vetassistant.notegeneration.SoapDraftService;
import com.vetassistant.notegeneration.SoapEditInvalidException;
import com.vetassistant.notegeneration.SoapEditRequest;
import com.vetassistant.session.rooms.SessionNotFoundException;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** SOAP draft retrieval and clinician editing endpoints. */
@RestController
public class SoapDraftController {
    private final SoapDraftService service;

    public SoapDraftController(SoapDraftService service) {
        this.service = service;
    }

    @GetMapping("/api/sessions/{sessionId}/soap")
    public SoapDraft getDraft(@PathVariable UUID sessionId) {
        return service.getDraft(sessionId);
    }

    @PutMapping("/api/sessions/{sessionId}/soap")
    public SoapDraft editDraft(@PathVariable UUID sessionId, @RequestBody SoapEditRequest request) {
        return service.editDraft(sessionId, request);
    }

    @ExceptionHandler(SoapApprovedLockedException.class)
    public ResponseEntity<Map<String, String>> approvedLocked(
            SoapApprovedLockedException exception) {
        return error(HttpStatus.FORBIDDEN, "SOAP_APPROVED_LOCKED", exception.getMessage());
    }

    @ExceptionHandler(SoapDraftNotFoundException.class)
    public ResponseEntity<Map<String, String>> draftNotFound(SoapDraftNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, "SOAP_DRAFT_NOT_FOUND", exception.getMessage());
    }

    @ExceptionHandler(SessionNotFoundException.class)
    public ResponseEntity<Map<String, String>> sessionNotFound(SessionNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, "SESSION_NOT_FOUND", exception.getMessage());
    }

    @ExceptionHandler(SoapEditInvalidException.class)
    public ResponseEntity<Map<String, String>> invalidEdit(SoapEditInvalidException exception) {
        return error(HttpStatus.BAD_REQUEST, "SOAP_EDIT_INVALID", exception.getMessage());
    }

    private ResponseEntity<Map<String, String>> error(
            HttpStatus status, String code, String message) {
        return ResponseEntity.status(status)
                .body(Map.of("code", code, "error", code, "message", message));
    }
}
