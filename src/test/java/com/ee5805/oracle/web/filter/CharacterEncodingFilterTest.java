package com.ee5805.oracle.web.filter;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.servlet.FilterChain;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import org.junit.jupiter.api.Test;

class CharacterEncodingFilterTest {
    @Test void appliesUtf8BeforeAnythingDownstreamReadsParameters() throws Exception {
        ServletRequest request = mock(ServletRequest.class);
        ServletResponse response = mock(ServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        AtomicBoolean encoded = new AtomicBoolean();
        doAnswer(invocation -> { encoded.set(true); return null; }).when(request).setCharacterEncoding("UTF-8");
        doAnswer(invocation -> { assertTrue(encoded.get()); request.getParameter("csrfToken"); return null; })
                .when(chain).doFilter(request, response);

        new CharacterEncodingFilter().doFilter(request, response, chain);

        verify(response).setCharacterEncoding("UTF-8");
        verify(chain).doFilter(request, response);
    }
}
