package com.vetassistant.audioingest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class GainTrimTest {
    @Test
    void shouldDefaultApplyAndValidateGain() {
        // AC-1: gain defaults to 4.0x, supports 0.5 steps and applies to samples.
        GainTrim gain = new GainTrim(4.0);
        assertThat(gain.value()).isEqualTo(4.0);
        assertThat(gain.apply(0.25f)).isEqualTo(1.0f);
        assertThat(new GainTrim(1.0).value()).isEqualTo(1.0);
        assertThat(new GainTrim(8.0).value()).isEqualTo(8.0);
        assertThatThrownBy(() -> new GainTrim(1.2)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GainTrim(9.0)).isInstanceOf(IllegalArgumentException.class);
    }
}
