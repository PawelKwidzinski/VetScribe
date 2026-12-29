package com.vetassistant.audioingest;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class AudioCaptureAssetsTest {
    @Test
    void shouldProvide48kHzWorkletCaptureAndSecureLifecycle() throws Exception {
        // AC-1/AC-2/AC-3: browser capture, gain, WSS and lifecycle hooks are present.
        String capture = Files.readString(Path.of("src/main/resources/static/js/audio-capture.js"));
        String worklet = Files.readString(Path.of("src/main/resources/static/js/pcm-worklet.js"));
        assertThat(capture)
                .contains("AudioWorkletNode")
                .contains("48000")
                .contains("wss://")
                .contains("8443")
                .contains("VetAudioPreflight.getGain")
                .contains("/recording/start")
                .contains("/recording/end")
                .contains("/recording/cancel");
        assertThat(worklet)
                .contains("Float32Array")
                .contains("parameters.gain")
                .contains("postMessage");
        String template = Files.readString(Path.of("src/main/jte/rooms/room.jte"));
        assertThat(template).contains("audio-capture.js");
    }
}
