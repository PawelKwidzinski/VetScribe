package com.vetassistant.asrorchestration;

import com.vetassistant.session.rooms.TranscriptRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Converts drained VAD speech into ordered volatile transcript segments. */
public final class IncrementalAsrService {
    private final PerRoomVadPipeline vadPipeline;
    private final WhisperSidecar whisperSidecar;
    private final AsrTranscriptStore transcriptStore;
    private final TranscriptRepository compatibilityRepository;
    private final AsrTextNormalizer normalizer;

    public IncrementalAsrService(
            PerRoomVadPipeline vadPipeline,
            WhisperSidecar whisperSidecar,
            AsrTranscriptStore transcriptStore,
            TranscriptRepository compatibilityRepository,
            LexiconRepository lexicons) {
        this.vadPipeline = Objects.requireNonNull(vadPipeline, "vadPipeline");
        this.whisperSidecar = Objects.requireNonNull(whisperSidecar, "whisperSidecar");
        this.transcriptStore = Objects.requireNonNull(transcriptStore, "transcriptStore");
        this.compatibilityRepository =
                Objects.requireNonNull(compatibilityRepository, "compatibilityRepository");
        this.normalizer = new AsrTextNormalizer(lexicons);
    }

    public List<TranscriptSegment> processRoom(UUID sessionId, int roomId) {
        List<SpeechSegment> speechSegments = vadPipeline.drain(roomId);
        List<TranscriptSegment> result = new ArrayList<>();
        for (SpeechSegment speech : speechSegments) {
            WhisperHypothesis hypothesis = whisperSidecar.transcribe(speech);
            String text = normalizer.normalize(hypothesis.text()).trim();
            if (text.isEmpty()) {
                continue;
            }
            TranscriptSegment segment =
                    transcriptStore.add(
                            sessionId,
                            roomId,
                            speech.startMs(),
                            speech.endMs(),
                            text,
                            com.vetassistant.session.rooms.SpeakerRole.UNKNOWN,
                            true);
            compatibilityRepository.addSegment(sessionId, text);
            result.add(segment);
        }
        return List.copyOf(result);
    }
}
