package com.vetassistant.notegeneration;

/** Explicit clinician confirmation required before a note can be approved. */
public record ApproveRequest(boolean confirmed) {}
