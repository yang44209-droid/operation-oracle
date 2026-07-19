package com.ee5805.oracle.web;

import com.ee5805.oracle.model.ResponseLanguage;
import com.ee5805.oracle.web.filter.UiLanguageFilter;
import java.io.IOException;
import java.util.Set;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/language")
public final class LanguageServlet extends HttpServlet {
    private static final Set<String> SAFE_RETURNS = Set.of("/", "/index.jsp", "/register", "/login", "/dashboard", "/fortune");
    @Override protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        ResponseLanguage language;
        try { language = strictLanguage(request.getParameter("language")); }
        catch (IllegalArgumentException exception) { response.sendError(HttpServletResponse.SC_BAD_REQUEST); return; }
        HttpSession session = request.getSession(false);
        if (session == null) session = request.getSession(true);
        session.setAttribute(UiLanguageFilter.SESSION_ATTRIBUTE, language);
        String target = safeReturn(request.getParameter("return"), session.getAttribute("userId") instanceof Long);
        response.sendRedirect(request.getContextPath() + target);
    }
    static ResponseLanguage strictLanguage(String value) {
        for (ResponseLanguage language : ResponseLanguage.values()) if (language.getCode().equals(value)) return language;
        throw new IllegalArgumentException("Unsupported UI language");
    }
    public static boolean isSafeReturn(String value) { return SAFE_RETURNS.contains(value); }
    static String safeReturn(String value, boolean authenticated) {
        return isSafeReturn(value) ? value : authenticated ? "/dashboard" : "/";
    }
}
