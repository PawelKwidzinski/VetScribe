package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

class OnnxSileroVadProbabilitySourceTest {
    @Test
    void shouldRunPreparedSileroV5ModelWhenAssetIsAvailable() {
        Path model = Path.of("models/silero_vad.onnx");
        Assumptions.assumeTrue(
                Files.isRegularFile(model), "Prepared Silero model is not installed");

        try (OnnxSileroVadProbabilitySource source =
                new OnnxSileroVadProbabilitySource(model.toString())) {
            float probability = source.probability(new byte[1024]);
            assertThat(probability).isBetween(0.0f, 1.0f);
        }
    }

    @Test
    void shouldSelectSpectralFallbackWhenModelIsMissing() {
        VadProbabilitySource source =
                new VadProbabilitySourceProvider("models/does-not-exist.onnx", true).get();

        assertThat(source).isInstanceOf(SpectralVadProbabilitySource.class);
    }
}
