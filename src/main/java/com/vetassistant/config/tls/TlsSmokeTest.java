package com.vetassistant.config.tls;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.URL;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "server.port=0",
            "tls.https-port=0",
            "tls.http-redirect-enabled=false",
            "TLS_KEYSTORE_PATH=file:/tmp/opencode/missing-tls-smoke-keystore.p12",
            "TLS_KEYSTORE_PASSWORD=devpassword",
            "TLS_KEY_PASSWORD=devpassword",
            "TLS_KEY_ALIAS=vetassistant"
        })
class TlsSmokeTest {
    @LocalServerPort private int port;

    @Test
    void shouldServeHttpsUsingClasspathFallback() throws Exception {
        // AC-1/AC-4: the real embedded server starts with the fallback and serves HTTPS.
        SSLContext sslContext = SSLContext.getInstance("TLS");
        sslContext.init(
                null,
                new TrustManager[] {
                    new X509TrustManager() {
                        @Override
                        public void checkClientTrusted(X509Certificate[] chain, String authType) {}

                        @Override
                        public void checkServerTrusted(X509Certificate[] chain, String authType) {}

                        @Override
                        public X509Certificate[] getAcceptedIssuers() {
                            return new X509Certificate[0];
                        }
                    }
                },
                new SecureRandom());
        HostnameVerifier hostnameVerifier = (hostname, session) -> true;
        URL url = URI.create("https://localhost:" + port + "/api/health").toURL();
        HttpsURLConnection connection = (HttpsURLConnection) url.openConnection();
        connection.setSSLSocketFactory(sslContext.getSocketFactory());
        connection.setHostnameVerifier(hostnameVerifier);

        assertThat(connection.getResponseCode()).isEqualTo(200);
        assertThat(new String(connection.getInputStream().readAllBytes())).contains("UP");
        connection.disconnect();
    }
}
