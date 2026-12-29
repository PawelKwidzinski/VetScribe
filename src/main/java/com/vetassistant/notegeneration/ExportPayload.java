package com.vetassistant.notegeneration;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Approved note in HTML and plain text, plus per-section plain text. */
public record ExportPayload(
        UUID sessionId,
        boolean approved,
        String html,
        String plain,
        Map<String, String> sectionPlain) {
    public ExportPayload {
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(html, "html");
        Objects.requireNonNull(plain, "plain");
        sectionPlain = Map.copyOf(sectionPlain);
    }
}
