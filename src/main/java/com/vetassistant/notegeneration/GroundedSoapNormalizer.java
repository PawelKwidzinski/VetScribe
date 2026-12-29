package com.vetassistant.notegeneration;

import com.vetassistant.asrorchestration.TranscriptSegment;
import com.vetassistant.session.rooms.SpeakerRole;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Transcript-grounded SOAP normalization and numeric hallucination guard. */
public final class GroundedSoapNormalizer {
    private static final Pattern NUMBER =
            Pattern.compile("(?<![\\p{L}\\p{N}])\\d+(?:[.,]\\d+)?(?![\\p{L}\\p{N}])");
    private final SpeakerRoleAttribution attribution = new SpeakerRoleAttribution();

    public SoapText normalize(List<TranscriptSegment> segments) {
        List<String> subject = new ArrayList<>();
        List<String> objective = new ArrayList<>();
        List<String> assessment = new ArrayList<>();
        List<String> plan = new ArrayList<>();
        for (TranscriptSegment segment : segments) {
            SpeakerRole role = attribution.attribute(segment);
            String text = clean(segment.text());
            switch (role) {
                case OWNER -> subject.add(normalizeOwner(text));
                case TECHNICIAN -> objective.add(text);
                case CLINICIAN -> {
                    assessment.add(text);
                    if (isPlan(text)) {
                        plan.add(text);
                    }
                    if (containsNumber(text)) {
                        objective.add(text);
                    }
                }
                case UNKNOWN -> {
                    // Unknown speech is not promoted to a clinical fact.
                }
            }
        }
        return new SoapText(
                String.join(" ", subject),
                String.join(" ", objective),
                String.join(" ", assessment),
                String.join(" ", plan));
    }

    public boolean hasGroundedNumbers(String candidate, List<TranscriptSegment> segments) {
        Set<String> transcriptNumbers = new HashSet<>();
        for (TranscriptSegment segment : segments) {
            transcriptNumbers.addAll(numbers(segment.text()));
        }
        return numbers(candidate).stream().allMatch(transcriptNumbers::contains);
    }

    private String normalizeOwner(String text) {
        String cleaned =
                text.replaceAll("(?i)\\b(strasznie|okropnie|przerażająco|okropny)\\b", "")
                        .replaceAll("\\s+", " ")
                        .trim();
        return "Właściciel zgłasza: " + cleaned;
    }

    private String clean(String text) {
        int colon = text.indexOf(':');
        return colon >= 0 ? text.substring(colon + 1).trim() : text.trim();
    }

    private boolean isPlan(String text) {
        String normalized = text.toLowerCase(Locale.ROOT);
        return normalized.contains("zalecam")
                || normalized.contains("plan")
                || normalized.contains("recepta")
                || normalized.contains("leczenie");
    }

    private boolean containsNumber(String text) {
        return !numbers(text).isEmpty();
    }

    private Set<String> numbers(String text) {
        Set<String> result = new HashSet<>();
        Matcher matcher = NUMBER.matcher(text);
        while (matcher.find()) {
            result.add(matcher.group().replace(',', '.'));
        }
        return result;
    }

    public record SoapText(String sectionS, String sectionO, String sectionA, String sectionP) {}
}
