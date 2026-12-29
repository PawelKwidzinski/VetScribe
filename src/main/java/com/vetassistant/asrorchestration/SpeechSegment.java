package com.vetassistant.asrorchestration;

import java.util.Arrays;
import java.util.Objects;

/** A speech utterance and its PCM16 audio, retained only in volatile RAM. */
public record SpeechSegment(byte[] pcm, int startMs, int endMs) {
    public SpeechSegment {
        Objects.requireNonNull(pcm, "pcm");
        if (pcm.length % 2 != 0 || startMs < 0 || endMs < startMs) {
            throw new IllegalArgumentException("Invalid speech segment bounds");
        }
        pcm = pcm.clone();
    }

    @Override
    public byte[] pcm() {
        return pcm.clone();
    }

    public int durationMs() {
        return endMs - startMs;
    }

    public byte[] pcmCopy() {
        return Arrays.copyOf(pcm, pcm.length);
    }
}
