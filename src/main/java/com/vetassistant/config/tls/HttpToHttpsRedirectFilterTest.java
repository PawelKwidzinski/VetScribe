package com.vetassistant.config.tls;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

class HttpToHttpsRedirectFilterTest {
    @Test
    void shouldRedirectInsecureRequestWithQueryString() throws Exception {
        // AC-3: the HTTP connector performs a real redirect, not just a connector flag.
        HttpToHttpsRedirectFilter filter = new HttpToHttpsRedirectFilter(8443, true);
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(request.isSecure()).thenReturn(false);
        when(request.getServerName()).thenReturn("vetscribe.lan");
        when(request.getRequestURI()).thenReturn("/api/health");
        when(request.getQueryString()).thenReturn("full=true");

        filter.doFilterInternal(request, response, chain);

        verify(response).sendRedirect("https://vetscribe.lan:8443/api/health?full=true");
        verifyNoInteractions(chain);
    }

    @Test
    void shouldPassSecureRequestThrough() throws Exception {
        HttpToHttpsRedirectFilter filter = new HttpToHttpsRedirectFilter(8443, true);
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(request.isSecure()).thenReturn(true);

        filter.doFilterInternal(request, response, chain);

        verify(chain).doFilter(request, response);
    }
}
