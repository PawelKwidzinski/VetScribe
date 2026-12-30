package com.vetassistant.privacy;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Read-only access to technical audit evidence without identity or clinical payloads. */
@RestController
public class AuditLogController {
    private static final String DEFAULT_PAGE = "1";
    private static final String DEFAULT_LIMIT = "20";
    private static final int MAX_LIMIT = 100;

    private final AuditLogWriter auditLogWriter;

    public AuditLogController(AuditLogWriter auditLogWriter) {
        this.auditLogWriter = auditLogWriter;
    }

    @GetMapping("/api/audit/logs")
    public AuditLogList getAuditLogs(
            @RequestParam(defaultValue = DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = DEFAULT_LIMIT) int limit,
            @RequestParam(required = false) UUID sessionId) {
        if (page < 1 || limit < 1 || limit > MAX_LIMIT) {
            throw new AuditLogInvalidPaginationException();
        }

        List<AuditEvent> events =
                sessionId == null
                        ? auditLogWriter.findAll()
                        : auditLogWriter.findBySessionId(sessionId);
        long requestedStart = (long) (page - 1) * limit;
        int fromIndex = (int) Math.min(requestedStart, events.size());
        int toIndex = (int) Math.min(requestedStart + limit, events.size());
        return new AuditLogList(events.subList(fromIndex, toIndex));
    }

    @ExceptionHandler(AuditLogInvalidPaginationException.class)
    public ResponseEntity<Map<String, String>> invalidPagination(
            AuditLogInvalidPaginationException exception) {
        return ResponseEntity.badRequest()
                .body(
                        Map.of(
                                "code",
                                "AUDIT_LOG_INVALID_PAGINATION",
                                "error",
                                "AUDIT_LOG_INVALID_PAGINATION",
                                "message",
                                exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> invalidParameter(
            MethodArgumentTypeMismatchException exception) {
        return ResponseEntity.badRequest()
                .body(
                        Map.of(
                                "code",
                                "AUDIT_LOG_INVALID_PARAMETER",
                                "error",
                                "AUDIT_LOG_INVALID_PARAMETER",
                                "message",
                                "Invalid audit log query parameter"));
    }
}
