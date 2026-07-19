package com.ee5805.oracle.web.filter;

import com.ee5805.oracle.security.CsrfTokenManager;
import java.io.IOException;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebFilter(urlPatterns = {"/register", "/login", "/logout", "/fortune"})
public final class CsrfFilter implements Filter {
    private final CsrfTokenManager tokens = new CsrfTokenManager();

    @Override
    public void doFilter(javax.servlet.ServletRequest request, javax.servlet.ServletResponse response,
                         FilterChain chain) throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        if ("POST".equalsIgnoreCase(httpRequest.getMethod())
                && !tokens.isValid(httpRequest.getSession(false), httpRequest.getParameter("csrfToken"))) {
            httpResponse.sendError(HttpServletResponse.SC_FORBIDDEN, "The form has expired. Please try again.");
            return;
        }
        chain.doFilter(request, response);
    }
}
