package com.vetassistant.config.tls;

import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.catalina.connector.Connector;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.Ssl;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Configures HTTPS, the HTTP redirect and the development keystore fallback. */
@Configuration(proxyBeanMethods = false)
public class TlsConfiguration {
    static final String FALLBACK_KEYSTORE = "classpath:certs/keystore.p12";

    @Bean
    WebServerFactoryCustomizer<TomcatServletWebServerFactory> webServerFactoryCustomizer(
            @Value("${TLS_KEYSTORE_PATH:file:/app/certs/keystore.p12}") String keyStorePath,
            @Value("${TLS_KEYSTORE_PASSWORD:devpassword}") String keyStorePassword,
            @Value("${TLS_KEY_PASSWORD:devpassword}") String keyPassword,
            @Value("${TLS_KEY_ALIAS:vetassistant}") String keyAlias,
            @Value("${HTTP_REDIRECT_PORT:8080}") int httpPort,
            @Value("${tls.https-port:8443}") int httpsPort,
            @Value("${tls.http-redirect-enabled:true}") boolean redirectEnabled) {
        return factory -> {
            Ssl ssl = new Ssl();
            ssl.setEnabled(true);
            ssl.setKeyStore(selectKeyStore(keyStorePath));
            ssl.setKeyStoreType("PKCS12");
            ssl.setKeyStorePassword(keyStorePassword);
            ssl.setKeyPassword(keyPassword);
            ssl.setKeyAlias(keyAlias);
            factory.setSsl(ssl);

            if (redirectEnabled) {
                factory.addConnectorCustomizers(connector -> connector.setRedirectPort(httpsPort));
                Connector httpConnector =
                        new Connector("org.apache.coyote.http11.Http11NioProtocol");
                httpConnector.setPort(httpPort);
                httpConnector.setSecure(false);
                httpConnector.setScheme("http");
                httpConnector.setRedirectPort(httpsPort);
                factory.addAdditionalConnectors(httpConnector);
            }
        };
    }

    static String selectKeyStore(String configuredPath) {
        if (configuredPath != null && configuredPath.startsWith("file:")) {
            Path path = Path.of(configuredPath.substring("file:".length()));
            if (Files.isRegularFile(path)) {
                return configuredPath;
            }
        }
        if (configuredPath != null && configuredPath.startsWith("classpath:")) {
            return configuredPath;
        }
        return FALLBACK_KEYSTORE;
    }
}
