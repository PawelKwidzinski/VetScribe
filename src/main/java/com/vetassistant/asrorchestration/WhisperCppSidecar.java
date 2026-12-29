package com.vetassistant.asrorchestration;

import com.vetassistant.config.tls.VetAssistantProperties;
import java.time.Duration;
import java.util.Objects;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

/** RAM-only whisper-server HTTP inference client. */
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
        body.add("response_format", "json");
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
        JsonNode metrics =
                response.path("segments").isArray() && !response.path("segments").isEmpty()
                        ? response.path("segments").get(0)
                        : response;
        return new WhisperHypothesis(
                text,
                (float) metrics.path("no_speech_prob").asDouble(0.0),
                (float) metrics.path("avg_logprob").asDouble(0.0),
                (float) metrics.path("compression_ratio").asDouble(0.0));
    }

    private static SimpleClientHttpRequestFactory requestFactory(Duration timeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        return factory;
    }
}
