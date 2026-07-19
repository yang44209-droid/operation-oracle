package com.ee5805.oracle.web;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.ee5805.oracle.model.Interest;
import com.ee5805.oracle.model.ResponseLanguage;
import com.ee5805.oracle.web.filter.UiLanguageFilter;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Set;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

class FortuneServletTest {
    @Test void strictlyParsesAndDeduplicatesInterests() {
        assertEquals(Set.of(Interest.CAREER, Interest.HEALTH), FortuneServlet.parseInterests(new String[]{"career", "health", "career"}));
        assertThrows(IllegalArgumentException.class, () -> FortuneServlet.parseInterests(null));
        assertThrows(IllegalArgumentException.class, () -> FortuneServlet.parseInterests(new String[0]));
        assertThrows(IllegalArgumentException.class, () -> FortuneServlet.parseInterests(new String[]{"career", "unknown"}));
        assertThrows(IllegalArgumentException.class, () -> FortuneServlet.parseInterests(new String[]{"Career"}));
    }

    @Test void responseLanguageComesOnlyFromSessionAndDefaultsToChinese() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getSession(false)).thenReturn(session);
        when(request.getParameter("language")).thenReturn("ja");
        when(session.getAttribute(UiLanguageFilter.SESSION_ATTRIBUTE)).thenReturn(ResponseLanguage.EN);
        assertEquals(ResponseLanguage.EN, UiLanguageFilter.currentLanguage(request));
        when(request.getSession(false)).thenReturn(null);
        assertEquals(ResponseLanguage.ZH_CN, UiLanguageFilter.currentLanguage(request));
    }

    @Test void fortuneFormHasNoSecondLanguageControl() throws Exception {
        String source = Files.readString(Paths.get("src/main/webapp/WEB-INF/views/fortune-form.jsp"));
        assertFalse(source.contains("name=\"language\""));
        assertFalse(source.contains("selectedLanguage"));
        assertTrue(source.contains("name=\"interests\""));
        assertTrue(source.contains("name=\"csrfToken\""));
    }
}
