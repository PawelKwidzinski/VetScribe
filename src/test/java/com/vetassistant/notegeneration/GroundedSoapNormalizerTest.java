package com.vetassistant.notegeneration;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.asrorchestration.TranscriptSegment;
import com.vetassistant.session.rooms.SpeakerRole;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GroundedSoapNormalizerTest {
    private final GroundedSoapNormalizer normalizer = new GroundedSoapNormalizer();

    @Test
    void shouldMapRolesAndNormalizeOwnerNarrativeWithoutInventedFacts() {
        List<TranscriptSegment> segments =
                List.of(
                        segment("Właściciel: pies strasznie kaszle od wczoraj", SpeakerRole.OWNER),
                        segment("Technik: temperatura 38,6", SpeakerRole.TECHNICIAN),
                        segment("Lekarz: szmer serca, zalecam kontrolę", SpeakerRole.CLINICIAN));

        GroundedSoapNormalizer.SoapText result = normalizer.normalize(segments);

        assertThat(result.sectionS()).contains("Właściciel", "kaszle");
        assertThat(result.sectionS()).doesNotContain("strasznie");
        assertThat(result.sectionO()).contains("38,6");
        assertThat(result.sectionA()).contains("szmer serca");
        assertThat(result.sectionP()).contains("kontrolę");
        assertThat(result.sectionS()).doesNotContain("39,1");
    }

    @Test
    void shouldRejectNumericHallucination() {
        List<TranscriptSegment> segments =
                List.of(segment("Temperatura 38,6", SpeakerRole.TECHNICIAN));

        assertThat(normalizer.hasGroundedNumbers("Temperatura 39,1", segments)).isFalse();
        assertThat(normalizer.hasGroundedNumbers("Temperatura 38,6", segments)).isTrue();
    }

    private TranscriptSegment segment(String text, SpeakerRole role) {
        return new TranscriptSegment(
                UUID.randomUUID(), UUID.randomUUID(), 1, 0, text, 0, 100, role, true);
    }
}
