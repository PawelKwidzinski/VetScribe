package com.vetassistant.privacy;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RamPurgeHelperTest {
    @Test
    void shouldClearBuffersDeterministicallyAndTrackLatency() {
        // AC-1: purge is deterministic and records elapsed milliseconds.
        List<String> audio = new ArrayList<>(List.of("pcm"));
        List<String> transcript = new ArrayList<>(List.of("text"));
        List<String> order = new ArrayList<>();
        RamPurgeable audioBuffer =
                () -> {
                    order.add("audio");
                    audio.clear();
                };
        RamPurgeable transcriptBuffer =
                () -> {
                    order.add("transcript");
                    transcript.clear();
                };

        RamPurgeResult result = new RamPurgeHelper().purge(List.of(audioBuffer, transcriptBuffer));

        assertThat(audio).isEmpty();
        assertThat(transcript).isEmpty();
        assertThat(order).containsExactly("audio", "transcript");
        assertThat(result.purgeLatencyMs()).isBetween(0L, 999L);
        assertThat(result.purgedAt()).isNotNull();
    }

    @Test
    void shouldMeasurePurgeLatencyInMilliseconds() {
        RamPurgeResult result =
                new RamPurgeHelper()
                        .purge(
                                List.of(() -> {
                                    try {
                                        Thread.sleep(20);
                                    } catch (InterruptedException exception) {
                                        Thread.currentThread().interrupt();
                                        throw new IllegalStateException(exception);
                                    }
                                }));

        assertThat(result.purgeLatencyMs()).isGreaterThanOrEqualTo(10).isLessThan(1000);
    }

    @Test
    void shouldCreateRamPurgedSuccessAuditEvidence() {
        // AC-4: purge evidence uses the technical event and measured latency.
        UUID sessionId = UUID.randomUUID();
        RamPurgeResult purge = new RamPurgeHelper().purge(List.of(() -> {}));

        AuditEvent event = AuditEvent.ramPurgedSuccess(sessionId, purge);

        assertThat(event.sessionId()).isEqualTo(sessionId);
        assertThat(event.eventType()).isEqualTo(AuditEventType.RAM_PURGED);
        assertThat(event.status()).isEqualTo("RAM_PURGED_SUCCESS");
        assertThat(event.purgeLatencyMs())
                .isEqualByComparingTo(BigDecimal.valueOf(purge.purgeLatencyMs()));
    }
}
