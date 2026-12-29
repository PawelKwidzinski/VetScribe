package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SpectralVadProbabilitySourceTest {
    @Test
    void shouldDistinguishSilenceFromSpectralSpeechLikeEnergy() {
        SpectralVadProbabilitySource source = new SpectralVadProbabilitySource();
        byte[] silence = new byte[1024];
        byte[] speech = new byte[1024];
        for (int i = 0; i < speech.length; i += 2) {
            short sample = (short) (i % 4 == 0 ? 12_000 : -12_000);
            speech[i] = (byte) (sample & 0xff);
            speech[i + 1] = (byte) ((sample >>> 8) & 0xff);
        }

        assertThat(source.probability(silence)).isLessThan(0.5f);
        assertThat(source.probability(speech)).isGreaterThan(0.5f);
    }
}
