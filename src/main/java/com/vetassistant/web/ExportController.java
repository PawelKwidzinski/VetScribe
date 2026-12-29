package com.vetassistant.web;

import com.vetassistant.notegeneration.ApprovedExportService;
import com.vetassistant.notegeneration.ExportNotApprovedException;
import com.vetassistant.notegeneration.ExportPayload;
import com.vetassistant.notegeneration.ExportSnapshotNotFoundException;
import com.vetassistant.session.rooms.SessionNotFoundException;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Approved dual-format export endpoint. */
@RestController
public class ExportController {
    private final ApprovedExportService service;

    public ExportController(ApprovedExportService service) {
        this.service = service;
    }

    @GetMapping("/api/sessions/{sessionId}/export")
    public ExportPayload getExport(@PathVariable UUID sessionId) {
        return service.getExport(sessionId);
    }

    @ExceptionHandler(ExportNotApprovedException.class)
    public ResponseEntity<Map<String, String>> notApproved(ExportNotApprovedException exception) {
        return error(HttpStatus.FORBIDDEN, "EXPORT_NOT_APPROVED", exception.getMessage());
    }

    @ExceptionHandler(ExportSnapshotNotFoundException.class)
    public ResponseEntity<Map<String, String>> snapshotNotFound(
            ExportSnapshotNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, "EXPORT_SNAPSHOT_NOT_FOUND", exception.getMessage());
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
