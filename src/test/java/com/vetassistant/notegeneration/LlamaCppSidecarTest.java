package com.vetassistant.notegeneration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.vetassistant.config.tls.VetAssistantProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class LlamaCppSidecarTest {
    @Test
    void shouldCallOpenAICompatibleChatCompletions() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        RestClient client = builder.baseUrl("http://bielik.test").build();
        server.expect(requestTo("http://bielik.test/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(
                        withSuccess(
                                "{\"choices\":[{\"message\":{\"content\":\"{\\\"S\\\":\\\"Owner\\\",\\\"O\\\":\\\"Vitals\\\",\\\"A\\\":\\\"Assessment\\\",\\\"P\\\":\\\"Plan\\\"}\"}}]}",
                                MediaType.APPLICATION_JSON));
        LlamaCppSidecar sidecar = new LlamaCppSidecar(client, new VetAssistantProperties.Bielik());

        String result = sidecar.synthesize("transcript");

        assertThat(result).contains("Owner", "Vitals", "Assessment", "Plan");
        server.verify();
    }
}
