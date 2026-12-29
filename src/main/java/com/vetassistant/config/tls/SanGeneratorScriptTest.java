package com.vetassistant.config.tls;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class SanGeneratorScriptTest {
    @Test
    void shouldGenerateKeystoreWithParameterizedSan() throws Exception {
        // AC-2: SAN can be changed at runtime without rebuilding the application image.
        Path tempRoot = Path.of("/tmp/opencode");
        Files.createDirectories(tempRoot);
        Path directory = Files.createTempDirectory(tempRoot, "san-generator-");
        Path keystore = directory.resolve("keystore.p12");
        ProcessBuilder generator =
                new ProcessBuilder("bash", "scripts/generate-san.sh").redirectErrorStream(true);
        generator.environment().put("SAN", "dns:vetscribe.test,ip:192.168.1.50");
        generator.environment().put("TLS_KEYSTORE_PATH", keystore.toString());
        generator.environment().put("TLS_KEYSTORE_PASSWORD", "devpassword");
        generator.environment().put("TLS_KEY_PASSWORD", "devpassword");
        Process process = generator.start();
        String output = new String(process.getInputStream().readAllBytes());
        assertThat(process.waitFor()).as(output).isEqualTo(0);

        ProcessBuilder inspector =
                new ProcessBuilder(
                                "keytool",
                                "-list",
                                "-v",
                                "-keystore",
                                keystore.toString(),
                                "-storetype",
                                "PKCS12",
                                "-storepass",
                                "devpassword")
                        .redirectErrorStream(true);
        Process inspection = inspector.start();
        String certificate = new String(inspection.getInputStream().readAllBytes());
        assertThat(inspection.waitFor()).as(certificate).isEqualTo(0);
        assertThat(certificate).contains("vetscribe.test").contains("192.168.1.50");
    }
}
