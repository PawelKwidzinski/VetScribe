package com.vetassistant.notegeneration;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.asrorchestration.IncrementalAsrService;
import com.vetassistant.asrorchestration.LexiconRepository;
import com.vetassistant.asrorchestration.OnnxSileroVadProbabilitySource;
import com.vetassistant.asrorchestration.PerRoomVadPipeline;
import com.vetassistant.asrorchestration.SileroVadSegmenter;
import com.vetassistant.asrorchestration.SpeechSegment;
import com.vetassistant.asrorchestration.WhisperCppSidecar;
import com.vetassistant.asrorchestration.WhisperSidecar;
import com.vetassistant.config.tls.HardwareProfile;
import com.vetassistant.config.tls.VetAssistantProperties;
import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.RoomAudioRingBufferRegistry;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import com.vetassistant.session.rooms.TranscriptRepository;
import com.vetassistant.session.rooms.WebSocketSessionRegistry;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.web.client.RestClient;

class RtxRecordingEndIntegrationTest {
    @Test
    void shouldDrainAndSynthesizeWithinRtxCudaBudgets() throws Exception {
        Assumptions.assumeTrue(
                Boolean.parseBoolean(System.getenv().getOrDefault("ASR_RTX_VALIDATION", "false")),
                "Set ASR_RTX_VALIDATION=true with running Whisper and Bielik sidecars");
        Path wav = Path.of("assets/vetscribe-human-voice.wav");
        Assumptions.assumeTrue(Files.isRegularFile(wav), "RTX speech fixture is missing");
        byte[] pcm = readPcm(wav);

        UUID sessionId = UUID.randomUUID();
        SessionRepository sessions = new SessionRepository();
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
        RoomAudioRingBufferRegistry rooms = new RoomAudioRingBufferRegistry();
        rooms.get(1).offer(pcm);
        AsrTranscriptStore transcripts = new AsrTranscriptStore();
        SoapDraftRepository drafts = new SoapDraftRepository();
        LexiconRepository lexicons = new LexiconRepository();

        VetAssistantProperties properties = new VetAssistantProperties();
        properties
                .getWhisper()
                .setServerUrl(
                        System.getenv()
                                .getOrDefault("WHISPER_SERVER_URL", "http://127.0.0.1:8081"));
        properties
                .getBielik()
                .setServerUrl(
                        System.getenv().getOrDefault("BIELIK_SERVER_URL", "http://127.0.0.1:8082"));
        properties.getBielik().setJsonGrammar(false);
        WhisperCppSidecar whisper =
                new WhisperCppSidecar(RestClient.builder(), properties.getWhisper(), lexicons);
        LlamaCppSidecar llama = new LlamaCppSidecar(RestClient.builder(), properties.getBielik());
        whisper.transcribe(new SpeechSegment(new byte[3_200], 0, 100));
        llama.synthesize("Reply with exactly OK");

        AtomicLong asrNanos = new AtomicLong();
        WhisperSidecar timedWhisper =
                segment -> {
                    long started = System.nanoTime();
                    try {
                        return whisper.transcribe(segment);
                    } finally {
                        asrNanos.addAndGet(System.nanoTime() - started);
                    }
                };

        try (OnnxSileroVadProbabilitySource vadSource =
                new OnnxSileroVadProbabilitySource("models/silero_vad.onnx")) {
            vadSource.probability(new byte[1_024]);
            vadSource.reset();
            PerRoomVadPipeline pipeline =
                    new PerRoomVadPipeline(rooms, new SileroVadSegmenter(vadSource));
            IncrementalAsrService asr =
                    new IncrementalAsrService(
                            pipeline,
                            timedWhisper,
                            transcripts,
                            new TranscriptRepository(),
                            lexicons);
            SoapSynthesisService synthesis =
                    new SoapSynthesisService(
                            sessions,
                            transcripts,
                            drafts,
                            llama,
                            new SynthesisCoordinator(
                                    HardwareProfile.RTX_CUDA, new SoloVulkanSwapGate()));
            RecordingEndOrchestrator orchestrator =
                    new RecordingEndOrchestrator(
                            sessions,
                            asr,
                            synthesis,
                            transcripts,
                            drafts,
                            new WebSocketSessionRegistry(),
                            Mockito.mock(AuditLogWriter.class));

            RecordingEndResult result = orchestrator.endRecording(sessionId);

            double audioSeconds = pcm.length / 2.0 / 16_000;
            double rtf = asrNanos.get() / 1_000_000_000.0 / audioSeconds;
            assertThat(result.drainLatencyMs()).isLessThanOrEqualTo(1_500);
            assertThat(rtf).isLessThanOrEqualTo(0.10);
            assertThat(transcripts.hasTranscript(sessionId)).isTrue();
            assertThat(transcripts.findBySessionId(sessionId)).isNotEmpty();
            assertThat(result.recordingState()).isEqualTo(RecordingState.ENDED);
            assertThat(result.soapDraft()).isNotNull();
            assertThat(rooms.get(1).queuePendingCount()).isZero();
            System.out.printf(
                    "RTX validation: drain=%d ms, ASR RTF=%.4f, synthesis=%d ms%n",
                    result.drainLatencyMs(), rtf, result.timeToSoapMs());
        }
    }

    private byte[] readPcm(Path path) throws Exception {
        try (AudioInputStream input = AudioSystem.getAudioInputStream(path.toFile())) {
            AudioFormat format = input.getFormat();
            assertThat(format.getSampleRate()).isEqualTo(16_000);
            assertThat(format.getChannels()).isEqualTo(1);
            assertThat(format.getSampleSizeInBits()).isEqualTo(16);
            return input.readAllBytes();
        }
    }
}
