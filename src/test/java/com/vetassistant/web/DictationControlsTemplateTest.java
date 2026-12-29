package com.vetassistant.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class DictationControlsTemplateTest {
    @Test
    void shouldProvideDictationControlsAndVolatileWiring() throws Exception {
        String template = Files.readString(Path.of("src/main/jte/rooms/review.jte"));
        String javascript = Files.readString(Path.of("src/main/resources/static/js/dictation.js"));

        assertThat(template)
                .contains(
                        "nagraj-dictation",
                        "dictation-section",
                        "dictation-transcript",
                        "dictation-error",
                        "dictation.js",
                        "data-approved");
        assertThat(javascript)
                .contains(
                        "/ws/dictation",
                        "RightControl",
                        "getUserMedia",
                        "AudioWorkletNode",
                        "send");
        assertThat(javascript).doesNotContain("MediaRecorder", "indexedDB");
    }
}
