package com.vetassistant.consent;

import java.util.List;
import java.util.Objects;

/** Versioned Polish consent clause contract. */
public record ConsentClause(String version, String text, List<String> citations) {
    public ConsentClause {
        if (!"v1.3".equals(version)) {
            throw new IllegalArgumentException("Unsupported consent clause version");
        }
        Objects.requireNonNull(text, "text");
        citations = List.copyOf(Objects.requireNonNull(citations, "citations"));
        if (citations.size() != 3) {
            throw new IllegalArgumentException("Exactly three GDPR/RODO citations are required");
        }
    }
}
