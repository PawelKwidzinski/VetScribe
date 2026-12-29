package com.vetassistant.scaffold;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class FrontendAssetsTest {
    @Test
    void shouldVendorHtmxAndAlpineLocally() throws IOException {
        // AC-2: browser libraries are vendored at their required versions.
        assertThat(resourceText("/static/vendor/htmx.min.js")).contains("2.0.4");
        assertThat(resourceText("/static/vendor/alpine.min.js")).contains("3.14.9");
    }

    @Test
    void shouldConfigureTailwindStandaloneCliBuild() throws IOException {
        // AC-2: Tailwind 4 has a standalone CLI build without a Node runtime.
        assertThat(resourceText("/static/css/input.css")).contains("@import \"tailwindcss\";");
        String buildScript = Files.readString(Path.of("scripts/build-css.sh"));
        assertThat(buildScript).contains("v4.3.5").contains("tailwindcss-linux-x64");
        assertThat(Files.readString(Path.of("Makefile"))).contains("css-build:");
    }

    private String resourceText(String path) throws IOException {
        try (InputStream input = getClass().getResourceAsStream(path)) {
            assertThat(input).as("classpath resource %s", path).isNotNull();
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
