package com.vetassistant.asrorchestration;

import com.vetassistant.config.tls.VetAssistantProperties;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import java.util.zip.GZIPOutputStream;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

/** RAM-only whisper.cpp HTTP inference client. */
public final class WhisperCppSidecar implements WhisperSidecar {
    private final RestClient client;
    private final LexiconRepository lexicons;

    public WhisperCppSidecar(RestClient client, LexiconRepository lexicons) {
        this.client = Objects.requireNonNull(client, "client");
        this.lexicons = Objects.requireNonNull(lexicons, "lexicons");
    }

    public WhisperCppSidecar(
            RestClient.Builder builder,
            VetAssistantProperties.Whisper properties,
            LexiconRepository lexicons) {
        this(
                builder.clone()
                        .baseUrl(properties.getServerUrl())
                        .requestFactory(requestFactory(properties.getTimeout()))
                        .build(),
                lexicons);
    }

    @Override
    public WhisperHypothesis transcribe(SpeechSegment segment) {
        ByteArrayResource audio =
                new ByteArrayResource(PcmWavEncoder.encode(segment.pcm(), 16_000)) {
                    @Override
                    public String getFilename() {
                        return "segment.wav";
                    }
                };
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", audio);
        body.add("prompt", String.join(", ", lexicons.whisperPrompts()));
        body.add("response_format", "verbose_json");
        body.add("language", "pl");
        try {
            JsonNode response =
                    client.post()
                            .uri("/inference")
                            .contentType(MediaType.MULTIPART_FORM_DATA)
                            .body(body)
                            .retrieve()
                            .body(JsonNode.class);
            return parse(response);
        } catch (ResourceAccessException exception) {
            throw new AsrSidecarException("Whisper sidecar timed out", true, exception);
        } catch (RestClientException exception) {
            throw new AsrSidecarException("Whisper sidecar is unavailable", false, exception);
        }
    }

    private WhisperHypothesis parse(JsonNode response) {
        if (response == null) {
            throw new AsrSidecarException("Whisper sidecar returned no response", false, null);
        }
        String text = response.path("text").asText("");
        if (text.isBlank()) {
            text = response.path("transcription").asText("");
        }
        JsonNode segments = response.path("segments");
        if (segments.isArray() && !segments.isEmpty()) {
            float noSpeechProbability = 0.0f;
            float logProbability = Float.POSITIVE_INFINITY;
            float compressionRatio = 0.0f;
            StringBuilder reconstructedText = new StringBuilder();
            boolean hasWordTimestamps = false;
            for (JsonNode segment : segments) {
                String segmentText = segment.path("text").asText("");
                JsonNode words = segment.path("words");
                if (words.isArray() && !words.isEmpty()) {
                    hasWordTimestamps = true;
                    for (JsonNode word : words) {
                        reconstructedText.append(word.path("word").asText(""));
                    }
                } else {
                    reconstructedText.append(segmentText);
                }
                noSpeechProbability =
                        Math.max(noSpeechProbability, metric(segment, "no_speech_prob"));
                logProbability = Math.min(logProbability, metric(segment, "avg_logprob"));
                compressionRatio = Math.max(compressionRatio, compressionRatio(segmentText));
            }
            if (hasWordTimestamps) {
                text = reconstructedText.toString();
            }
            return new WhisperHypothesis(
                    text, noSpeechProbability, logProbability, compressionRatio);
        }
        return new WhisperHypothesis(
                text,
                metric(response, "no_speech_prob"),
                metric(response, "avg_logprob"),
                compressionRatio(text));
    }

    private static float metric(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null ? Float.NaN : (float) value.asDouble();
    }

    private static float compressionRatio(String text) {
        String stripped = text.trim();
        if (stripped.isEmpty()) {
            return 0.0f;
        }
        byte[] input = stripped.getBytes(StandardCharsets.UTF_8);
        try {
            ByteArrayOutputStream compressed = new ByteArrayOutputStream();
            try (GZIPOutputStream gzip = new GZIPOutputStream(compressed)) {
                gzip.write(input);
            }
            return (float) (input.length / (double) compressed.size());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static SimpleClientHttpRequestFactory requestFactory(Duration timeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        return factory;
    }
}
