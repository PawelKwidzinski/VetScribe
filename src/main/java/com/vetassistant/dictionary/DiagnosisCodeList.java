package com.vetassistant.dictionary;

import java.util.List;
import java.util.Objects;

/** Validated diagnosis entries for a session, ready for approved export. */
public record DiagnosisCodeList(List<DiagnosisCodeEntry> entries) {
    public DiagnosisCodeList {
        Objects.requireNonNull(entries, "entries");
        entries = List.copyOf(entries);
    }
}
