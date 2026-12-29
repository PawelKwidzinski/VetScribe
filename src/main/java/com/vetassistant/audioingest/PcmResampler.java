package com.vetassistant.audioingest;

/** Converts mono Float32 48 kHz samples to little-endian mono PCM16 16 kHz. */
public final class PcmResampler {
    private PcmResampler() {
        // Utility class.
    }

    public static byte[] toPcm16(float[] input) {
        int outputFrames = input.length / 3;
        byte[] output = new byte[outputFrames * 2];
        for (int frame = 0; frame < outputFrames; frame++) {
            double average = 0;
            for (int offset = 0; offset < 3; offset++) {
                average += input[frame * 3 + offset];
            }
            average /= 3;
            average = Math.max(-1.0, Math.min(1.0, average));
            short value = (short) Math.round(average * 32767);
            output[frame * 2] = (byte) (value & 0xFF);
            output[frame * 2 + 1] = (byte) ((value >> 8) & 0xFF);
        }
        return output;
    }
}
