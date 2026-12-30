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
    private final AsrConcurrencyLimiter limiter;
    private final WhisperConfidenceGate confidenceGate = new WhisperConfidenceGate();
    private final TranscriptDeduplicator deduplicator = new TranscriptDeduplicator();

    public IncrementalAsrService(
            PerRoomVadPipeline vadPipeline,
            WhisperSidecar whisperSidecar,
            AsrTranscriptStore transcriptStore,
            TranscriptRepository compatibilityRepository,
            LexiconRepository lexicons) {
        this(
                vadPipeline,
                whisperSidecar,
                transcriptStore,
                compatibilityRepository,
                lexicons,
                new AsrConcurrencyLimiter());
    }

    public IncrementalAsrService(
            PerRoomVadPipeline vadPipeline,
            WhisperSidecar whisperSidecar,
            AsrTranscriptStore transcriptStore,
            TranscriptRepository compatibilityRepository,
            LexiconRepository lexicons,
            AsrConcurrencyLimiter limiter) {
        this.vadPipeline = Objects.requireNonNull(vadPipeline, "vadPipeline");
        this.whisperSidecar = Objects.requireNonNull(whisperSidecar, "whisperSidecar");
        this.transcriptStore = Objects.requireNonNull(transcriptStore, "transcriptStore");
        this.compatibilityRepository =
                Objects.requireNonNull(compatibilityRepository, "compatibilityRepository");
        this.normalizer = new AsrTextNormalizer(lexicons);
        this.limiter = Objects.requireNonNull(limiter, "limiter");
    }

    public List<TranscriptSegment> processRoom(UUID sessionId, int roomId) {
        long drainStarted = System.nanoTime();
        try {
            List<TranscriptSegment> result = new ArrayList<>();
            while (true) {
                List<SpeechSegment> speechSegments = vadPipeline.drain(sessionId, roomId);
                if (speechSegments.isEmpty()) {
                    break;
                }
                result.addAll(processSegments(sessionId, roomId, speechSegments));
                if (vadPipeline.pendingCount(roomId) == 0) {
                    break;
                }
            }
            return List.copyOf(result);
        } finally {
            limiter.recordDrainLatency(
                    java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(
                            System.nanoTime() - drainStarted));
        }
    }

    /** Runs inference for already drained VAD segments without holding the PCM queue. */
    public List<TranscriptSegment> processSegments(
            UUID sessionId, int roomId, List<SpeechSegment> speechSegments) {
        List<TranscriptSegment> result = new ArrayList<>();
        if (speechSegments.isEmpty()) {
            return List.of();
        }
        try {
            for (SpeechSegment speech : speechSegments) {
                AsrRequest request = new AsrRequest(sessionId, roomId, speech, InferenceKind.FINAL);
                if (!limiter.enqueue(request)) {
                    continue;
                }
                AsrRequest queued = limiter.dequeue().orElse(null);
                if (queued == null) {
                    continue;
                }
                TranscriptSegment segment =
                        limiter.execute(
                                queued,
                                () -> transcribeAndStore(sessionId, roomId, queued.segment()));
                if (segment != null) {
                    result.add(segment);
                }
            }
        } catch (RuntimeException exception) {
            vadPipeline.requeue(roomId);
            throw exception;
        }
        return List.copyOf(result);
    }

    private TranscriptSegment transcribeAndStore(UUID sessionId, int roomId, SpeechSegment speech) {
        WhisperHypothesis hypothesis = whisperSidecar.transcribe(speech);
        if (!confidenceGate.accepts(hypothesis)) {
            return null;
        }
        String text = normalizer.normalize(hypothesis.text()).trim();
        if (text.isEmpty()) {
            return null;
        }
        boolean duplicate =
                transcriptStore.findBySessionId(sessionId).stream()
                        .anyMatch(existing -> deduplicator.isDuplicate(existing.text(), text));
        if (duplicate) {
            return null;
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
        return segment;
    }
}
