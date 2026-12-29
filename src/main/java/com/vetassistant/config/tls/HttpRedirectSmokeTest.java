package com.vetassistant.config.tls;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.HttpURLConnection;
import java.net.URI;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
        properties = {
            "server.port=18443",
            "tls.https-port=18443",
            "HTTP_REDIRECT_PORT=18080",
            "tls.http-redirect-enabled=true",
            "TLS_KEYSTORE_PATH=file:/tmp/opencode/missing-http-redirect-keystore.p12",
            "TLS_KEYSTORE_PASSWORD=devpassword",
            "TLS_KEY_PASSWORD=devpassword",
            "TLS_KEY_ALIAS=vetassistant"
        })
class HttpRedirectSmokeTest {
    @Test
    void shouldRedirectHttpToHttps() throws Exception {
        // AC-3: verify the actual network response from both embedded connectors.
        HttpURLConnection connection =
                (HttpURLConnection)
                        URI.create("http://localhost:18080/api/health").toURL().openConnection();
        connection.setInstanceFollowRedirects(false);

        assertThat(connection.getResponseCode()).isEqualTo(302);
        assertThat(connection.getHeaderField("Location"))
                .isEqualTo("https://localhost:18443/api/health");
        connection.disconnect();
    }
}
