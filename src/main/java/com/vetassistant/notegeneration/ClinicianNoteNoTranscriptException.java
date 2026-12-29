package com.vetassistant.notegeneration;

/** Raised when clinician-only regeneration has no transcript to ground it. */
public class ClinicianNoteNoTranscriptException extends RuntimeException {
    public ClinicianNoteNoTranscriptException(String message) {
        super(message);
    }
}
