package com.vetassistant.web;

import com.vetassistant.notegeneration.ApprovalConfirmationException;
import com.vetassistant.notegeneration.ApprovalResult;
import com.vetassistant.notegeneration.ApproveRequest;
import com.vetassistant.notegeneration.SoapApprovalService;
import com.vetassistant.notegeneration.SoapApprovedLockedException;
import com.vetassistant.notegeneration.SoapDraftNotFoundException;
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

/** Explicit clinician approval endpoint. */
@RestController
public class ApprovalController {
    private final SoapApprovalService service;

    public ApprovalController(SoapApprovalService service) {
        this.service = service;
    }

    @PostMapping("/api/sessions/{sessionId}/approve")
    public ApprovalResult approve(
            @PathVariable UUID sessionId, @RequestBody ApproveRequest request) {
        return service.approve(sessionId, request);
    }

    @ExceptionHandler(ApprovalConfirmationException.class)
    public ResponseEntity<Map<String, String>> confirmationRequired(
            ApprovalConfirmationException exception) {
        return error(
                HttpStatus.BAD_REQUEST, "APPROVAL_CONFIRMATION_REQUIRED", exception.getMessage());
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

    private ResponseEntity<Map<String, String>> error(
            HttpStatus status, String code, String message) {
        return ResponseEntity.status(status)
                .body(Map.of("code", code, "error", code, "message", message));
    }
}
