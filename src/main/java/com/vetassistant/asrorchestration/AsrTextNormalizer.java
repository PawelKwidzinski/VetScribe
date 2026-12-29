package com.vetassistant.asrorchestration;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/** Applies prepared veterinary ASR corrections without changing numeric punctuation. */
public final class AsrTextNormalizer {
    private final LexiconRepository lexicons;

    public AsrTextNormalizer(LexiconRepository lexicons) {
        this.lexicons = Objects.requireNonNull(lexicons, "lexicons");
    }

    public String normalize(String text) {
        String normalized = Objects.requireNonNull(text, "text");
        Object corrections = lexicons.asrCorrections().get("corrections");
        if (!(corrections instanceof List<?> entries)) {
            return normalized;
        }
        for (Object entry : entries) {
            if (!(entry instanceof Map<?, ?> correction)) {
                continue;
            }
            String canonical = String.valueOf(correction.get("canonical"));
            String variants = String.valueOf(correction.get("likelyWhisperTypos"));
            for (String variant : variants.split(",")) {
                String trimmed = variant.trim();
                if (!trimmed.isEmpty()) {
                    normalized =
                            Pattern.compile(
                                            "(?<![\\p{L}\\p{N}])"
                                                    + Pattern.quote(trimmed)
                                                    + "(?![\\p{L}\\p{N}])",
                                            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)
                                    .matcher(normalized)
                                    .replaceAll(
                                            java.util.regex.Matcher.quoteReplacement(canonical));
                }
            }
        }
        return normalized;
    }
}
