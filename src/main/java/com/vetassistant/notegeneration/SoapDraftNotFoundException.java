package com.vetassistant.notegeneration;

import java.util.UUID;

/** Raised when no volatile SOAP draft exists for a session. */
public class SoapDraftNotFoundException extends RuntimeException {
    public SoapDraftNotFoundException(UUID sessionId) {
        super("SOAP_DRAFT_NOT_FOUND: " + sessionId);
    }
}
