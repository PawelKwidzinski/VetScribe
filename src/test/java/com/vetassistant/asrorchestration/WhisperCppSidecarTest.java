package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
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
                .andExpect(content().string(containsString("verbose_json")))
                .andRespond(
                        withSuccess(
                                "{\"text\":\"Cerenia 38,6\",\"segments\":[{\"text\":\"Cerenia 38,6\",\"avg_logprob\":-0.2,\"no_speech_prob\":0.1}]}",
                                MediaType.APPLICATION_JSON));
        WhisperCppSidecar sidecar = new WhisperCppSidecar(client, new LexiconRepository());

        WhisperHypothesis result =
                sidecar.transcribe(new SpeechSegment(new byte[] {1, 0, 2, 0}, 0, 32));

        assertThat(result.text()).isEqualTo("Cerenia 38,6");
        assertThat(result.noSpeechProbability()).isEqualTo(0.1f);
        assertThat(result.logProbability()).isEqualTo(-0.2f);
        assertThat(result.compressionRatio()).isGreaterThan(0);
        server.verify();
    }

    @Test
    void shouldAggregateWorstMetricsAcrossSegments() throws IOException {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        RestClient client = builder.baseUrl("http://whisper.test").build();
        server.expect(requestTo("http://whisper.test/inference"))
                .andRespond(
                        withSuccess(
                                "{\"text\":\"good bad bad bad\",\"segments\":[{\"text\":\"good\",\"avg_logprob\":-0.1,\"no_speech_prob\":0.1},{\"text\":\"bad bad bad\",\"avg_logprob\":-2.0,\"no_speech_prob\":0.9}]}",
                                MediaType.APPLICATION_JSON));
        WhisperCppSidecar sidecar = new WhisperCppSidecar(client, new LexiconRepository());

        WhisperHypothesis result = sidecar.transcribe(new SpeechSegment(new byte[] {1, 0}, 0, 32));

        assertThat(result.noSpeechProbability()).isEqualTo(0.9f);
        assertThat(result.logProbability()).isEqualTo(-2.0f);
        server.verify();
    }

    @Test
    void shouldComputeCompressionRatioForRepetitiveText() throws IOException {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        RestClient client = builder.baseUrl("http://whisper.test").build();
        String repetitiveText = "ha ".repeat(100);
        server.expect(requestTo("http://whisper.test/inference"))
                .andRespond(
                        withSuccess(
                                "{\"text\":\""
                                        + repetitiveText
                                        + "\",\"segments\":[{\"text\":\""
                                        + repetitiveText
                                        + "\",\"avg_logprob\":-0.1,\"no_speech_prob\":0.1}]}",
                                MediaType.APPLICATION_JSON));
        WhisperCppSidecar sidecar = new WhisperCppSidecar(client, new LexiconRepository());

        WhisperHypothesis result = sidecar.transcribe(new SpeechSegment(new byte[] {1, 0}, 0, 32));

        assertThat(result.compressionRatio()).isGreaterThan(2.4f);
        server.verify();
    }

    @Test
    void shouldReconstructTextFromWordTimestamps() throws IOException {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        RestClient client = builder.baseUrl("http://whisper.test").build();
        server.expect(requestTo("http://whisper.test/inference"))
                .andRespond(
                        withSuccess(
                                "{\"text\":\"zj\\nadł\",\"segments\":[{\"text\":\"zj\\nadł\",\"avg_logprob\":-0.1,\"no_speech_prob\":0.1,\"words\":[{\"word\":\" z\"},{\"word\":\"jadł\"}]}]}",
                                MediaType.APPLICATION_JSON));
        WhisperCppSidecar sidecar = new WhisperCppSidecar(client, new LexiconRepository());

        WhisperHypothesis result = sidecar.transcribe(new SpeechSegment(new byte[] {1, 0}, 0, 32));

        assertThat(result.text()).isEqualTo(" zjadł");
        server.verify();
    }
}
