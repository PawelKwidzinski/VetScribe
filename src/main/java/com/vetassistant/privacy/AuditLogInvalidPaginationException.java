package com.vetassistant.privacy;

/** Raised when audit evidence pagination violates the API bounds. */
public class AuditLogInvalidPaginationException extends RuntimeException {
    public AuditLogInvalidPaginationException() {
        super("page must be at least 1 and limit must be between 1 and 100");
    }
}
