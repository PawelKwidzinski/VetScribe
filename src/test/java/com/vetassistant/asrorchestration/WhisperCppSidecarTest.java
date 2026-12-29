package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class WhisperCppSidecarTest {
    @Test
    void shouldUploadWavBytesToInMemoryInferenceEndpoint() throws IOException {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        RestClient client = builder.baseUrl("http://whisper.test").build();
        server.expect(requestTo("http://whisper.test/inference"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"text\":\"Cerenia 38,6\"}", MediaType.APPLICATION_JSON));
        WhisperCppSidecar sidecar = new WhisperCppSidecar(client, new LexiconRepository());

        WhisperHypothesis result =
                sidecar.transcribe(new SpeechSegment(new byte[] {1, 0, 2, 0}, 0, 32));

        assertThat(result.text()).isEqualTo("Cerenia 38,6");
        server.verify();
    }
}
