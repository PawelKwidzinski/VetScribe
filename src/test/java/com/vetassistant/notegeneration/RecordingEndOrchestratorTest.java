package com.vetassistant.notegeneration;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.asrorchestration.IncrementalAsrService;
import com.vetassistant.asrorchestration.LexiconRepository;
import com.vetassistant.asrorchestration.PerRoomVadPipeline;
import com.vetassistant.asrorchestration.SpeechSegment;
import com.vetassistant.asrorchestration.WhisperHypothesis;
import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.RoomAudioRingBufferRegistry;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import com.vetassistant.session.rooms.TranscriptRepository;
import com.vetassistant.session.rooms.WebSocketSessionRegistry;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class RecordingEndOrchestratorTest {
    @Test
    void shouldDrainTrailingSpeechBeforeSynthesisAndReturnVolatileDraft() throws IOException {
        List<String> calls = new ArrayList<>();
        Fixture fixture = new Fixture(calls, true);
        RecordingEndOrchestrator orchestrator = fixture.orchestrator();

        RecordingEndResult result = orchestrator.endRecording(fixture.sessionId);

        assertThat(calls).containsExactly("asr", "llm");
        assertThat(result.soapDraft().sectionO()).contains("14,2");
        assertThat(result.recordingState()).isEqualTo(RecordingState.ENDED);
        assertThat(result.drainLatencyMs()).isGreaterThanOrEqualTo(0);
        assertThat(result.timeToSoapMs()).isGreaterThanOrEqualTo(0);
        assertThat(result.metrics()).isEmpty();
        assertThat(fixture.transcripts.hasTranscript(fixture.sessionId)).isTrue();
        assertThat(fixture.rooms.get(1).queuePendingCount()).isZero();
        assertThat(fixture.stateDuringAsr).isEqualTo(RecordingState.ENDED);
    }

    @Test
    void shouldCreateEmptyDraftWithoutCallingSidecarWhenNoSpeechExists() throws IOException {
        List<String> calls = new ArrayList<>();
        Fixture fixture = new Fixture(calls, false);

        RecordingEndResult result = fixture.orchestrator().endRecording(fixture.sessionId);

        assertThat(calls).isEmpty();
        assertThat(result.soapDraft().sectionS()).isEmpty();
        assertThat(result.soapDraft().sectionO()).isEmpty();
    }

    private static final class Fixture {
        private final UUID sessionId = UUID.randomUUID();
        private final SessionRepository sessions = new SessionRepository();
        private final RoomAudioRingBufferRegistry rooms = new RoomAudioRingBufferRegistry();
        private final AsrTranscriptStore transcripts = new AsrTranscriptStore();
        private final SoapDraftRepository drafts = new SoapDraftRepository();
        private final IncrementalAsrService asr;
        private final SoapSynthesisService synthesis;
        private RecordingState stateDuringAsr;

        private Fixture(List<String> calls, boolean speech) throws IOException {
            sessions.save(
                    new Session(
                            sessionId,
                            1,
                            Species.Dog,
                            ConsentState.CONSENT_GRANTED,
                            "v1.3",
                            Instant.now(),
                            false,
                            true,
                            RecordingState.RECORDING,
                            null,
                            Instant.now(),
                            null,
                            false));
            if (speech) {
                rooms.get(1).offer(new byte[] {1, 0});
            }
            PerRoomVadPipeline pipeline =
                    new PerRoomVadPipeline(
                            rooms,
                            (pcm, sampleRate) ->
                                    speech ? List.of(new SpeechSegment(pcm, 0, 32)) : List.of());
            asr =
                    new IncrementalAsrService(
                            pipeline,
                            segment -> {
                                stateDuringAsr =
                                        sessions.findById(sessionId).orElseThrow().recordingState();
                                calls.add("asr");
                                return new WhisperHypothesis("Puls 14,2", 0.1f, -0.2f, 1.1f);
                            },
                            transcripts,
                            new TranscriptRepository(),
                            new LexiconRepository());
            synthesis =
                    new SoapSynthesisService(
                            sessions,
                            transcripts,
                            drafts,
                            prompt -> {
                                calls.add("llm");
                                return "{\"S\":\"\",\"O\":\"Puls 14,2\",\"A\":\"\",\"P\":\"\"}";
                            });
        }

        private RecordingEndOrchestrator orchestrator() {
            return new RecordingEndOrchestrator(
                    sessions,
                    asr,
                    synthesis,
                    transcripts,
                    drafts,
                    new WebSocketSessionRegistry(),
                    Mockito.mock(AuditLogWriter.class));
        }
    }
}
