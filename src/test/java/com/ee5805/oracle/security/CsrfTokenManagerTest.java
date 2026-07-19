package com.ee5805.oracle.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import javax.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

class CsrfTokenManagerTest {
    private final CsrfTokenManager tokens = new CsrfTokenManager();

    @Test
    void acceptsCorrectToken() {
        HttpSession session = sessionWith("expected-token");
        assertTrue(tokens.isValid(session, "expected-token"));
    }

    @Test
    void rejectsWrongToken() {
        assertFalse(tokens.isValid(sessionWith("expected-token"), "wrong-token"));
    }

    @Test
    void rejectsMissingToken() {
        assertFalse(tokens.isValid(sessionWith("expected-token"), null));
        assertFalse(tokens.isValid(null, "expected-token"));
    }

    private HttpSession sessionWith(String token) {
        HttpSession session = mock(HttpSession.class);
        when(session.getAttribute(CsrfTokenManager.SESSION_ATTRIBUTE)).thenReturn(token);
        return session;
    }
}
