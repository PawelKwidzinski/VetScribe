package com.vetassistant.notegeneration;

/** Raised when clinician approval was not explicitly confirmed. */
public class ApprovalConfirmationException extends RuntimeException {
    public ApprovalConfirmationException() {
        super("APPROVAL_CONFIRMATION_REQUIRED");
    }
}
