package com.vetassistant.notegeneration;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.asrorchestration.TranscriptSegment;
import com.vetassistant.session.rooms.SpeakerRole;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SpeakerRoleAttributionTest {
    private final SpeakerRoleAttribution attribution = new SpeakerRoleAttribution();

    @Test
    void shouldResolveOwnerClinicianAndTechnicianFromSingleStream() {
        assertThat(attribution.attribute(segment("Właściciel mówi, że pies strasznie kaszle")))
                .isEqualTo(SpeakerRole.OWNER);
        assertThat(attribution.attribute(segment("Lekarz stwierdza szmer serca")))
                .isEqualTo(SpeakerRole.CLINICIAN);
        assertThat(attribution.attribute(segment("Technik mierzy temperaturę 38,6")))
                .isEqualTo(SpeakerRole.TECHNICIAN);
    }

    @Test
    void shouldPreserveExplicitRole() {
        TranscriptSegment segment =
                new TranscriptSegment(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        1,
                        0,
                        "text",
                        0,
                        10,
                        SpeakerRole.CLINICIAN,
                        true);
        assertThat(attribution.attribute(segment)).isEqualTo(SpeakerRole.CLINICIAN);
    }

    private TranscriptSegment segment(String text) {
        return new TranscriptSegment(
                UUID.randomUUID(),
                UUID.randomUUID(),
                1,
                0,
                text,
                0,
                100,
                SpeakerRole.UNKNOWN,
                true);
    }
}
