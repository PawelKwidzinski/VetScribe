package com.vetassistant.diagnostics;

import com.vetassistant.asrorchestration.VadProbabilitySource;
import com.vetassistant.config.tls.VetAssistantProperties;
import java.time.Duration;
import java.util.Objects;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** Probes local inference HTTP endpoints and the initialized VAD runtime. */
@Component
public class RestSidecarStatusProbe implements SidecarStatusProbe {
    private static final Duration HEALTH_TIMEOUT = Duration.ofSeconds(1);

    private final VetAssistantProperties properties;
    private final ObjectProvider<VadProbabilitySource> vadProbabilitySource;

    public RestSidecarStatusProbe(
            VetAssistantProperties properties,
            ObjectProvider<VadProbabilitySource> vadProbabilitySource) {
        this.properties = Objects.requireNonNull(properties, "properties");
        this.vadProbabilitySource =
                Objects.requireNonNull(vadProbabilitySource, "vadProbabilitySource");
    }

    @Override
    public HealthReport.SidecarStatuses check() {
        return new HealthReport.SidecarStatuses(
                httpStatus(properties.getWhisper().getServerUrl()),
                vadStatus(),
                httpStatus(properties.getBielik().getServerUrl()));
    }

    private String vadStatus() {
        try {
            return vadProbabilitySource.getIfAvailable() == null ? "UNAVAILABLE" : "UP";
        } catch (RuntimeException exception) {
            return "UNAVAILABLE";
        }
    }

    private String httpStatus(String baseUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(HEALTH_TIMEOUT);
        requestFactory.setReadTimeout(HEALTH_TIMEOUT);
        RestClient client =
                RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
        try {
            client.get().uri("/health").retrieve().toBodilessEntity();
            return "UP";
        } catch (RestClientResponseException exception) {
            return "DOWN";
        } catch (RestClientException exception) {
            return "UNAVAILABLE";
        }
    }
}
