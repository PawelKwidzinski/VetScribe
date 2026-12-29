package com.vetassistant.asrorchestration;

/** Local whisper.cpp inference boundary. */
@FunctionalInterface
public interface WhisperSidecar {
    WhisperHypothesis transcribe(SpeechSegment segment);
}
