package com.vetassistant.config.tls;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Redirects plain HTTP requests to the secured HTTPS connector. */
@Component
public class HttpToHttpsRedirectFilter extends OncePerRequestFilter {
    private final int httpsPort;
    private final boolean redirectEnabled;

    public HttpToHttpsRedirectFilter(
            @Value("${tls.https-port:8443}") int httpsPort,
            @Value("${tls.http-redirect-enabled:true}") boolean redirectEnabled) {
        this.httpsPort = httpsPort;
        this.redirectEnabled = redirectEnabled;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (redirectEnabled && !request.isSecure()) {
            String query = request.getQueryString();
            String location =
                    "https://"
                            + request.getServerName()
                            + ":"
                            + httpsPort
                            + request.getRequestURI()
                            + (query == null ? "" : "?" + query);
            response.sendRedirect(location);
            return;
        }
        filterChain.doFilter(request, response);
    }
}
