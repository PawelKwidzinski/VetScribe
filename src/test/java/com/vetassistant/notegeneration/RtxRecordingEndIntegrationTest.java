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
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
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
    void shouldDrainAndSynthesizeWithinHardwareBudgets() throws Exception {
        HardwareProfile profile =
                HardwareProfile.fromId(System.getenv().getOrDefault("ASR_PROFILE", "rtx-cuda"));
        Assumptions.assumeTrue(
                Boolean.parseBoolean(
                        System.getenv()
                                .getOrDefault(
                                        "ASR_HARDWARE_VALIDATION",
                                        System.getenv()
                                                .getOrDefault("ASR_RTX_VALIDATION", "false"))),
                "Set ASR_HARDWARE_VALIDATION=true and ASR_PROFILE with running sidecars");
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
        properties.getWhisper().setComputePlacement(profile.getWhisperComputePlacement());
        properties.getBielik().setLoadMode(profile.getLoadMode());
        properties.getBielik().setParallel(profile == HardwareProfile.RTX_HYBRID ? 2 : 1);
        if (profile == HardwareProfile.SOLO_VULKAN) {
            properties.getBielik().setModelAlias("minitron-7b");
        }
        properties.getBielik().setJsonGrammar(false);
        WhisperCppSidecar whisper =
                new WhisperCppSidecar(RestClient.builder(), properties.getWhisper(), lexicons);
        LlamaCppSidecar llamaClient =
                new LlamaCppSidecar(RestClient.builder(), properties.getBielik());
        LlamaSidecar llama = llamaClient;
        if (profile == HardwareProfile.SOLO_VULKAN) {
            llama =
                    new SoloVulkanSidecarSwitcher(
                            llamaClient,
                            System.getenv()
                                    .getOrDefault(
                                            "SOLO_WHISPER_CONTAINER", "vetscribe-solo-whisper"),
                            System.getenv()
                                    .getOrDefault("SOLO_BIELIK_CONTAINER", "vetscribe-solo-bielik"),
                            properties.getBielik().getServerUrl());
        }
        whisper.transcribe(new SpeechSegment(new byte[3_200], 0, 100));
        if (profile != HardwareProfile.SOLO_VULKAN) {
            llama.synthesize("Reply with exactly OK");
        }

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
                            new SynthesisCoordinator(profile, new SoloVulkanSwapGate()));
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
            if (profile == HardwareProfile.RTX_CUDA) {
                assertThat(result.drainLatencyMs()).isLessThanOrEqualTo(1_500);
                assertThat(rtf).isLessThanOrEqualTo(0.10);
            } else {
                assertThat(rtf).isLessThanOrEqualTo(0.35);
            }
            assertThat(transcripts.hasTranscript(sessionId)).isTrue();
            assertThat(transcripts.findBySessionId(sessionId)).isNotEmpty();
            assertThat(result.recordingState()).isEqualTo(RecordingState.ENDED);
            assertThat(result.soapDraft()).isNotNull();
            assertThat(rooms.get(1).queuePendingCount()).isZero();
            System.out.printf(
                    "%s validation: drain=%d ms, ASR RTF=%.4f, synthesis=%d ms%n",
                    profile.getId(), result.drainLatencyMs(), rtf, result.timeToSoapMs());
        }
    }

    private static final class SoloVulkanSidecarSwitcher implements LlamaSidecar {
        private final LlamaCppSidecar delegate;
        private final String whisperContainer;
        private final String bielikContainer;
        private final String healthUrl;
        private boolean switched;

        private SoloVulkanSidecarSwitcher(
                LlamaCppSidecar delegate,
                String whisperContainer,
                String bielikContainer,
                String serverUrl) {
            this.delegate = delegate;
            this.whisperContainer = whisperContainer;
            this.bielikContainer = bielikContainer;
            this.healthUrl = serverUrl + (serverUrl.endsWith("/") ? "health" : "/health");
        }

        @Override
        public String synthesize(String prompt) {
            if (!switched) {
                run("docker", "stop", whisperContainer);
                run("docker", "start", bielikContainer);
                awaitHealth();
                switched = true;
            }
            try {
                return delegate.synthesize(prompt);
            } finally {
                run("docker", "stop", bielikContainer);
            }
        }

        private void awaitHealth() {
            HttpClient client =
                    HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build();
            for (int attempt = 0; attempt < 60; attempt++) {
                try {
                    HttpResponse<String> response =
                            client.send(
                                    HttpRequest.newBuilder(URI.create(healthUrl))
                                            .timeout(Duration.ofSeconds(1))
                                            .build(),
                                    HttpResponse.BodyHandlers.ofString());
                    if (response.statusCode() == 200) {
                        return;
                    }
                } catch (IOException exception) {
                    // The model is still loading.
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(
                            "Interrupted while waiting for Bielik", exception);
                }
                try {
                    Thread.sleep(500);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(
                            "Interrupted while waiting for Bielik", exception);
                }
            }
            throw new IllegalStateException("Bielik did not become healthy: " + healthUrl);
        }

        private static void run(String... command) {
            try {
                Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
                String output = new String(process.getInputStream().readAllBytes());
                int exitCode = process.waitFor();
                if (exitCode != 0) {
                    throw new IllegalStateException(
                            "Command failed: " + String.join(" ", command) + "\n" + output);
                }
            } catch (IOException exception) {
                throw new IllegalStateException(
                        "Could not execute: " + String.join(" ", command), exception);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(
                        "Interrupted while executing Docker command", exception);
            }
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
