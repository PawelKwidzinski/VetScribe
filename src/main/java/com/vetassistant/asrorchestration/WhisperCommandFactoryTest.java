package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.config.tls.ComputePlacement;
import com.vetassistant.config.tls.VetAssistantProperties;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

class WhisperCommandFactoryTest {
    @Test
    void shouldBuildConfigurableWhisperServerCommand() throws IOException {
        VetAssistantProperties properties = new VetAssistantProperties();
        properties.getWhisper().setModelPath("/models/voxmedic.bin");
        properties.getWhisper().setThreads(8);
        properties.getWhisper().setComputePlacement(ComputePlacement.CUDA);
        properties.getWhisper().setTimeout(Duration.ofSeconds(30));
        properties.getWhisper().setNoFallback(true);
        List<String> command =
                new WhisperCommandFactory()
                        .command(properties.getWhisper(), new LexiconRepository());

        assertThat(command).contains("whisper-server", "-m", "/models/voxmedic.bin", "-t", "8");
        assertThat(command).contains("--no-fallback", "--prompt", "-l", "pl");
        assertThat(command).contains("-dev");
        assertThat(command).doesNotContain("--no-gpu");
    }

    @Test
    void shouldDisableGpuForCpuPlacement() throws IOException {
        VetAssistantProperties properties = new VetAssistantProperties();
        properties.getWhisper().setComputePlacement(ComputePlacement.CPU);

        List<String> command =
                new WhisperCommandFactory()
                        .command(properties.getWhisper(), new LexiconRepository());

        assertThat(command).contains("--no-gpu");
    }
}
