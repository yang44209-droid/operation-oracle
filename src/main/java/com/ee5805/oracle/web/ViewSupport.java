package com.ee5805.oracle.web;

import com.ee5805.oracle.security.CsrfTokenManager;
import javax.servlet.http.HttpServletRequest;

final class ViewSupport {
    private static final CsrfTokenManager CSRF_TOKENS = new CsrfTokenManager();

    private ViewSupport() {
    }

    static void exposeCsrfToken(HttpServletRequest request) {
        request.setAttribute("csrfToken", CSRF_TOKENS.getOrCreate(request.getSession(true)));
    }
}
