package com.ee5805.oracle.security;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ee5805.oracle.model.User;
import java.time.LocalDate;
import java.time.LocalTime;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

class AuthSessionManagerTest {
    @Test
    void rotatesIdAndStoresOnlyRequiredIdentityAttributes() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getSession(true)).thenReturn(session);
        User user = new User(42L, "oracle_user", "secret-hash", "Hong Kong",
                LocalDate.of(2000, 1, 2), LocalTime.of(13, 45), "Asia/Hong_Kong");

        new AuthSessionManager().establish(request, user);

        verify(request).changeSessionId();
        verify(session).setMaxInactiveInterval(30 * 60);
        verify(session).setAttribute("userId", 42L);
        verify(session).setAttribute("username", "oracle_user");
    }
}
