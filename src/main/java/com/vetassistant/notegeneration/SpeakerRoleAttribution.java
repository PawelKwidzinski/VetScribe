package com.vetassistant.notegeneration;

import com.vetassistant.asrorchestration.TranscriptSegment;
import com.vetassistant.session.rooms.SpeakerRole;
import java.util.Locale;
import java.util.Set;

/** Deterministic role hints for a single triadic transcript stream. */
public final class SpeakerRoleAttribution {
    private static final Set<String> TECHNICIAN =
            Set.of("technik", "technika", "mierzy", "pomiar", "zmierzy");
    private static final Set<String> CLINICIAN =
            Set.of(
                    "lekarz",
                    "badanie",
                    "osłuch",
                    "szmer",
                    "rozpoznanie",
                    "diagnoza",
                    "zalecam",
                    "leczenie",
                    "recepta");
    private static final Set<String> OWNER =
            Set.of("właściciel", "właściciela", "pies", "kota", "objawy", "od wczoraj");

    public SpeakerRole attribute(TranscriptSegment segment) {
        if (segment.speakerRole() != null && segment.speakerRole() != SpeakerRole.UNKNOWN) {
            return segment.speakerRole();
        }
        String text = segment.text().toLowerCase(Locale.ROOT);
        if (containsAny(text, TECHNICIAN)) {
            return SpeakerRole.TECHNICIAN;
        }
        if (containsAny(text, CLINICIAN)) {
            return SpeakerRole.CLINICIAN;
        }
        if (containsAny(text, OWNER)) {
            return SpeakerRole.OWNER;
        }
        return SpeakerRole.UNKNOWN;
    }

    private boolean containsAny(String text, Set<String> terms) {
        return terms.stream().anyMatch(text::contains);
    }
}
