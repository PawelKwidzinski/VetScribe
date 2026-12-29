package com.vetassistant.asrorchestration;

import java.util.Locale;

/** Target SOAP section for a clinician dictation clip. */
public enum DictationSection {
    S,
    O,
    A,
    P;

    public static DictationSection fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("section is required");
        }
        return valueOf(value.toUpperCase(Locale.ROOT));
    }
}
