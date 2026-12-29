package com.vetassistant.notegeneration;

/** Raised when an approved SOAP draft is edited or regenerated. */
public class SoapApprovedLockedException extends RuntimeException {
    public SoapApprovedLockedException(String message) {
        super(message);
    }
}
