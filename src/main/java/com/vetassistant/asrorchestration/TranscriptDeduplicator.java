package com.vetassistant.asrorchestration;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Words-only duplicate detection while retaining the original clinical text. */
public final class TranscriptDeduplicator {
    public List<String> deduplicate(List<String> hypotheses) {
        Set<String> seen = new HashSet<>();
        List<String> result = new ArrayList<>();
        for (String hypothesis : hypotheses) {
            if (seen.add(normalize(hypothesis))) {
                result.add(hypothesis);
            }
        }
        return List.copyOf(result);
    }

    public boolean isDuplicate(String first, String second) {
        return normalize(first).equals(normalize(second));
    }

    private String normalize(String text) {
        String normalized = text.toLowerCase(Locale.ROOT);
        normalized = normalized.replaceAll("(?<=\\d)[,.](?=\\d)", ".");
        normalized = normalized.replaceAll("[^\\p{L}\\p{N}]+", " ");
        return normalized.trim().replaceAll("\\s+", " ");
    }
}
