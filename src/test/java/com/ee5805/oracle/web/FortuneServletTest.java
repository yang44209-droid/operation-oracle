package com.ee5805.oracle.web;

import static org.junit.jupiter.api.Assertions.*;
import com.ee5805.oracle.model.Interest;
import com.ee5805.oracle.model.ResponseLanguage;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FortuneServletTest {
    @Test void strictlyParsesAndDeduplicatesInterests() {
        assertEquals(Set.of(Interest.CAREER, Interest.HEALTH),
                FortuneServlet.parseInterests(new String[]{"career", "health", "career"}));
        assertThrows(IllegalArgumentException.class, () -> FortuneServlet.parseInterests(null));
        assertThrows(IllegalArgumentException.class, () -> FortuneServlet.parseInterests(new String[0]));
        assertThrows(IllegalArgumentException.class, () -> FortuneServlet.parseInterests(new String[]{"career", "unknown"}));
        assertThrows(IllegalArgumentException.class, () -> FortuneServlet.parseInterests(new String[]{"Career"}));
    }

    @Test void strictlyParsesLanguage() {
        assertEquals(ResponseLanguage.ZH_CN, FortuneServlet.parseLanguage("zh-CN"));
        assertEquals(ResponseLanguage.EN, FortuneServlet.parseLanguage("en"));
        assertEquals(ResponseLanguage.JA, FortuneServlet.parseLanguage("ja"));
        assertThrows(IllegalArgumentException.class, () -> FortuneServlet.parseLanguage(null));
        assertThrows(IllegalArgumentException.class, () -> FortuneServlet.parseLanguage("EN"));
    }
}
