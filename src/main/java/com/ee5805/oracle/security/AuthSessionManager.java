package com.ee5805.oracle.security;

import com.ee5805.oracle.model.User;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

public final class AuthSessionManager {
    static final int TIMEOUT_SECONDS = 30 * 60;

    public void establish(HttpServletRequest request, User user) {
        HttpSession session = request.getSession(true);
        request.changeSessionId();
        session.setMaxInactiveInterval(TIMEOUT_SECONDS);
        session.setAttribute("userId", user.getUserId());
        session.setAttribute("username", user.getUsername());
    }
}
