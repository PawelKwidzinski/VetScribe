package com.vetassistant.web;

import com.vetassistant.dictionary.DiagnosisApprovedLockedException;
import com.vetassistant.dictionary.DiagnosisCodeEntry;
import com.vetassistant.dictionary.DiagnosisCodeList;
import com.vetassistant.dictionary.DiagnosisCodeRequest;
import com.vetassistant.dictionary.DiagnosisCodeService;
import com.vetassistant.dictionary.DiagnosisCodeUnknownException;
import com.vetassistant.session.rooms.SessionNotFoundException;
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

/** Volatile diagnosis-code validation and grounded retrieval endpoints. */
@RestController
public class DiagnosisCodeController {
    private final DiagnosisCodeService service;

    public DiagnosisCodeController(DiagnosisCodeService service) {
        this.service = service;
    }

    @PostMapping("/api/sessions/{sessionId}/diagnosis-codes")
    @ResponseStatus(HttpStatus.CREATED)
    public DiagnosisCodeEntry addDiagnosisCode(
            @PathVariable UUID sessionId, @RequestBody DiagnosisCodeRequest request) {
        return service.addDiagnosisCode(sessionId, request.srwCode());
    }

    @GetMapping("/api/sessions/{sessionId}/diagnosis-codes")
    public DiagnosisCodeList getDiagnosisCodes(@PathVariable UUID sessionId) {
        return new DiagnosisCodeList(service.getDiagnosisCodes(sessionId));
    }

    @ExceptionHandler(DiagnosisCodeUnknownException.class)
    public ResponseEntity<Map<String, String>> unknownCode(
            DiagnosisCodeUnknownException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(error("DIAGNOSIS_CODE_UNKNOWN", exception.getMessage()));
    }

    @ExceptionHandler(DiagnosisApprovedLockedException.class)
    public ResponseEntity<Map<String, String>> approvedLocked(
            DiagnosisApprovedLockedException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(error("SOAP_APPROVED_LOCKED", exception.getMessage()));
    }

    @ExceptionHandler(SessionNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(SessionNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(error("SESSION_NOT_FOUND", exception.getMessage()));
    }

    private Map<String, String> error(String code, String message) {
        return Map.of("code", code, "error", code, "message", message);
    }
}
