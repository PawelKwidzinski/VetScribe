package com.vetassistant.asrorchestration;

import java.util.List;

/** Segments PCM16 audio into speech utterances. */
@FunctionalInterface
public interface VadSegmenter {
    List<SpeechSegment> segment(byte[] pcm, int sampleRate);
}
