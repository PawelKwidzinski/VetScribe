package com.vetassistant.audioingest;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.junit.jupiter.api.Test;

class PcmResamplerTest {
    @Test
    void shouldDownsampleFloat32ToLittleEndianPcm16() {
        // AC-1: 48 kHz Float32 becomes 16 kHz mono PCM16 without decimal/byte shifts.
        float[] input = new float[6];
        java.util.Arrays.fill(input, 0.5f);
        byte[] pcm = PcmResampler.toPcm16(input);

        assertThat(pcm).hasSize(4);
        ByteBuffer buffer = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN);
        assertThat(buffer.getShort()).isEqualTo((short) 16384);
        assertThat(buffer.getShort()).isEqualTo((short) 16384);
    }

    @Test
    void shouldIgnoreIncompleteOutputFrameAndClampSamples() {
        float[] input = {2.0f, 2.0f, 2.0f, -2.0f};
        byte[] pcm = PcmResampler.toPcm16(input);

        assertThat(pcm).hasSize(2);
        ByteBuffer buffer = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN);
        assertThat(buffer.getShort()).isEqualTo((short) 32767);
    }
}
