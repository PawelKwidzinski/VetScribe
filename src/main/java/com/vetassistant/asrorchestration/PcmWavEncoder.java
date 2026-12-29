package com.vetassistant.asrorchestration;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** Encodes PCM16 mono audio as WAV bytes without creating a file. */
public final class PcmWavEncoder {
    private PcmWavEncoder() {}

    public static byte[] encode(byte[] pcm, int sampleRate) {
        Objects.requireNonNull(pcm, "pcm");
        if (pcm.length % 2 != 0 || sampleRate <= 0) {
            throw new IllegalArgumentException("Invalid PCM16 audio");
        }
        ByteArrayOutputStream output = new ByteArrayOutputStream(44 + pcm.length);
        writeAscii(output, "RIFF");
        writeLittleEndian(output, 36 + pcm.length, 4);
        writeAscii(output, "WAVE");
        writeAscii(output, "fmt ");
        writeLittleEndian(output, 16, 4);
        writeLittleEndian(output, 1, 2);
        writeLittleEndian(output, 1, 2);
        writeLittleEndian(output, sampleRate, 4);
        writeLittleEndian(output, sampleRate * 2, 4);
        writeLittleEndian(output, 2, 2);
        writeLittleEndian(output, 16, 2);
        writeAscii(output, "data");
        writeLittleEndian(output, pcm.length, 4);
        output.writeBytes(pcm);
        return output.toByteArray();
    }

    private static void writeAscii(ByteArrayOutputStream output, String value) {
        output.writeBytes(value.getBytes(StandardCharsets.US_ASCII));
    }

    private static void writeLittleEndian(ByteArrayOutputStream output, long value, int bytes) {
        for (int i = 0; i < bytes; i++) {
            output.write((int) (value >>> (8 * i)) & 0xff);
        }
    }
}
