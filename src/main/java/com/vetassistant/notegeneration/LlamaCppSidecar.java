package com.vetassistant.notegeneration;

import com.vetassistant.config.tls.VetAssistantProperties;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

/** OpenAI-compatible llama.cpp/Bielik HTTP client. */
public final class LlamaCppSidecar implements LlamaSidecar {
    private final RestClient client;
    private final VetAssistantProperties.Bielik properties;

    public LlamaCppSidecar(RestClient client, VetAssistantProperties.Bielik properties) {
        this.client = Objects.requireNonNull(client, "client");
        this.properties = Objects.requireNonNull(properties, "properties");
    }

    public LlamaCppSidecar(RestClient.Builder builder, VetAssistantProperties.Bielik properties) {
        this(
                builder.clone()
                        .baseUrl(properties.getServerUrl())
                        .requestFactory(requestFactory(properties.getTimeout()))
                        .build(),
                properties);
    }

    @Override
    public String synthesize(String prompt) {
        Map<String, Object> request = new java.util.LinkedHashMap<>();
        request.put("model", properties.getModelAlias());
        request.put(
                "messages",
                List.of(
                        Map.of(
                                "role",
                                "user",
                                "content",
                                Objects.requireNonNull(prompt, "prompt"))));
        request.put("temperature", properties.getTemperature());
        request.put("max_tokens", properties.getMaxTokens());
        if (properties.isJsonGrammar()) {
            request.put("response_format", Map.of("type", "json_object"));
        }
        try {
            JsonNode response =
                    client.post()
                            .uri("/v1/chat/completions")
                            .body(request)
                            .retrieve()
                            .body(JsonNode.class);
            if (response == null
                    || !response.path("choices").isArray()
                    || response.path("choices").isEmpty()) {
                throw new LlamaSidecarException("Bielik returned no completion", false, null);
            }
            return response.path("choices").get(0).path("message").path("content").asText("");
        } catch (ResourceAccessException exception) {
            throw new LlamaSidecarException("Bielik sidecar timed out", true, exception);
        } catch (RestClientException exception) {
            throw new LlamaSidecarException("Bielik sidecar is unavailable", false, exception);
        }
    }

    private static SimpleClientHttpRequestFactory requestFactory(Duration timeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        return factory;
    }
}
