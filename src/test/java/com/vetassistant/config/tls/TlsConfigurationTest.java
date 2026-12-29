package com.vetassistant.config.tls;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;

class TlsConfigurationTest {
    private final TlsConfiguration configuration = new TlsConfiguration();

    @Test
    void shouldUseBindMountedKeystoreWhenPresent(@TempDir Path tempDir) throws IOException {
        // AC-1: an existing bind-mounted PKCS12 keystore takes precedence.
        Path keyStore = Files.createFile(tempDir.resolve("keystore.p12"));
        String configuredPath = "file:" + keyStore;
        TomcatServletWebServerFactory factory = customize(configuredPath, true);

        assertThat(factory.getSsl().isEnabled()).isTrue();
        assertThat(factory.getSsl().getKeyStore()).isEqualTo(configuredPath);
        assertThat(factory.getSsl().getKeyStoreType()).isEqualTo("PKCS12");
    }

    @Test
    void shouldFallBackToClasspathKeystoreWhenBindMountIsMissing() {
        // AC-1: a missing bind mount must not prevent HTTPS startup.
        TomcatServletWebServerFactory factory =
                customize("file:/tmp/opencode/missing-vetassistant-keystore.p12", true);

        assertThat(factory.getSsl().getKeyStore()).isEqualTo("classpath:certs/keystore.p12");
    }

    @Test
    void shouldRedirectHttpToHttps() {
        // AC-3: HTTP is available only as a redirect to the HTTPS port.
        TomcatServletWebServerFactory factory = customize("file:certs/keystore.p12", true);

        assertThat(factory.getAdditionalConnectors()).hasSize(1);
        assertThat(factory.getAdditionalConnectors().getFirst().getPort()).isEqualTo(8080);
        assertThat(factory.getAdditionalConnectors().getFirst().getRedirectPort()).isEqualTo(8443);
        assertThat(factory.getAdditionalConnectors().getFirst().getScheme()).isEqualTo("http");
    }

    @Test
    void shouldAllowRedirectToBeDisabledForRandomPortSmokeTests() {
        TomcatServletWebServerFactory factory = customize("file:certs/keystore.p12", false);

        assertThat(factory.getAdditionalConnectors()).isEmpty();
    }

    private TomcatServletWebServerFactory customize(String keyStorePath, boolean redirectEnabled) {
        WebServerFactoryCustomizer<TomcatServletWebServerFactory> customizer =
                configuration.webServerFactoryCustomizer(
                        keyStorePath,
                        "devpassword",
                        "devpassword",
                        "vetassistant",
                        8080,
                        8443,
                        redirectEnabled);
        TomcatServletWebServerFactory factory = new TomcatServletWebServerFactory();
        customizer.customize(factory);
        return factory;
    }
}
