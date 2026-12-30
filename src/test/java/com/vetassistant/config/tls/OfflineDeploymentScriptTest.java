package com.vetassistant.config.tls;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OfflineDeploymentScriptTest {
    private static final Path ROOT = Path.of("").toAbsolutePath();

    @Test
    void shouldSelectEveryValidProfileFromEnvironmentAndRejectInvalidValues(@TempDir Path tempDir)
            throws Exception {
        for (String profile : List.of("rtx-hybrid", "solo-vulkan", "rtx-cuda")) {
            Path env = tempDir.resolve(profile + ".env");
            Files.writeString(env, "VETASSISTANT_PROFILE=" + profile + "\n");
            ProcessResult result =
                    run("bash", "scripts/profile-probe.sh", "--config-only", env.toString());
            assertThat(result.exitCode()).as(result.output()).isZero();
            assertThat(result.output()).contains(profile);
        }

        Path invalid = tempDir.resolve("invalid.env");
        Files.writeString(invalid, "VETASSISTANT_PROFILE=not-a-profile\n");
        ProcessResult result =
                run("bash", "scripts/profile-probe.sh", "--config-only", invalid.toString());
        assertThat(result.exitCode()).isNotZero();
        assertThat(result.output()).contains("Unknown hardware profile", "not-a-profile");

        Path invalidMode = tempDir.resolve("invalid-mode.env");
        Files.writeString(invalidMode, "VETASSISTANT_PROFILE=rtx-hybrid\nBIELIK_LOAD_MODE=mlock\n");
        ProcessResult modeResult =
                run("bash", "scripts/profile-probe.sh", "--config-only", invalidMode.toString());
        assertThat(modeResult.exitCode()).isNotZero();
        assertThat(modeResult.output()).contains("host mlock is forbidden");
    }

    @Test
    void shouldProvideOfflineSaveLoadAndNoBuildInstallationScripts() throws IOException {
        String bundle = Files.readString(ROOT.resolve("scripts/build-offline-bundle.sh"));
        String install = Files.readString(ROOT.resolve("scripts/install-offline-bundle.sh"));
        assertThat(bundle).contains("docker save", "images/", "models/", "srw-vet-pl.csv");
        assertThat(install).contains("docker load", "--no-build");
        assertThat(install).doesNotContain("pull_policy: always");
        assertThat(
                        install.lines()
                                .map(String::stripLeading)
                                .filter(line -> !line.startsWith("#"))
                                .noneMatch(line ->
                                        line.startsWith("mvn ")
                                                || line.startsWith("java ")
                                                || line.startsWith("git ")))
                .isTrue();
    }

    @Test
    void shouldGenerateSanWithoutHostJdkOrImageRebuild() throws IOException {
        String generator = Files.readString(ROOT.resolve("scripts/generate-san.sh"));
        assertThat(generator).contains("keytool", "docker run", "--pull=never");
        assertThat(generator).contains("TLS_KEYTOOL_IMAGE", "SAN");
        assertThat(generator).doesNotContain("docker build", "mvn ", "git ");
    }

    @Test
    void shouldDocumentDriverRequirementsDeliveryOrderAndOfflineOperation() throws IOException {
        String documentation =
                Files.readString(ROOT.resolve("README.md"))
                        + Files.readString(ROOT.resolve("DEPLOYMENT.md"));
        assertThat(documentation)
                .contains("rtx-hybrid", "solo-vulkan", "rtx-cuda")
                .contains("AMD Vulkan", "NVIDIA", "CUDA", "CDI", "SELinux")
                .contains("docker save", "docker load", "--no-build")
                .contains("telemetry");
    }

    private ProcessResult run(String... command) throws Exception {
        ProcessBuilder builder = new ProcessBuilder(command).redirectErrorStream(true);
        if (command.length > 3) {
            builder.environment().put("VETASSISTANT_ENV_FILE", command[3]);
        }
        Process process = builder.start();
        String output = new String(process.getInputStream().readAllBytes());
        return new ProcessResult(process.waitFor(), output);
    }

    private record ProcessResult(int exitCode, String output) {}
}
