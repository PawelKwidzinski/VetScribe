package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class TranscriptDeduplicatorTest {
    private final TranscriptDeduplicator deduplicator = new TranscriptDeduplicator();

    @Test
    void shouldRemoveDuplicateWordsWhilePreservingPunctuationAndDecimals() {
        List<String> result =
                deduplicator.deduplicate(
                        List.of(
                                "Temperatura wynosi 38,6 stopni.",
                                "temperatura wynosi 38.6 stopni",
                                "Puls wynosi 14,2"));

        assertThat(result).hasSize(2);
        assertThat(result.getFirst()).isEqualTo("Temperatura wynosi 38,6 stopni.");
        assertThat(result.get(1)).isEqualTo("Puls wynosi 14,2");
    }

    @Test
    void shouldKeepDistinctClinicalValues() {
        assertThat(deduplicator.deduplicate(List.of("Temperatura 38,6", "Temperatura 39,1")))
                .hasSize(2);
    }
}
