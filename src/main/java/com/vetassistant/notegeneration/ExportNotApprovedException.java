package com.vetassistant.notegeneration;

/** Raised when a note is exported before explicit clinician approval. */
public class ExportNotApprovedException extends RuntimeException {
    public ExportNotApprovedException() {
        super("EXPORT_NOT_APPROVED");
    }
}
