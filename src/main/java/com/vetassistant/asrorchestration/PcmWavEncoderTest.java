package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class PcmWavEncoderTest {
    @Test
    void shouldEncodePcm16AsWavInMemory() {
        byte[] wav = PcmWavEncoder.encode(new byte[] {1, 0, 2, 0}, 16_000);

        assertThat(new String(wav, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("RIFF");
        assertThat(new String(wav, 8, 4, StandardCharsets.US_ASCII)).isEqualTo("WAVE");
        assertThat(wav).hasSize(44 + 4);
        assertThat(wav[40]).isEqualTo((byte) 4);
    }
}
