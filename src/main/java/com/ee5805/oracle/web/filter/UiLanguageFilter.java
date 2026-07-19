package com.ee5805.oracle.web.filter;

import com.ee5805.oracle.model.ResponseLanguage;
import com.ee5805.oracle.web.UiMessages;
import java.io.IOException;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

public final class UiLanguageFilter implements Filter {
    public static final String SESSION_ATTRIBUTE = "uiLanguage";
    @Override public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest http = (HttpServletRequest) request;
        HttpSession session = http.getSession(false);
        Object saved = session == null ? null : session.getAttribute(SESSION_ATTRIBUTE);
        ResponseLanguage language = saved instanceof ResponseLanguage ? (ResponseLanguage) saved : ResponseLanguage.ZH_CN;
        request.setAttribute("ui", UiMessages.forLanguage(language));
        chain.doFilter(request, response);
    }
}
