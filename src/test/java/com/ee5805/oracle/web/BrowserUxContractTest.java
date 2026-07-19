package com.ee5805.oracle.web;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class BrowserUxContractTest {
    @Test void timezoneOptionsAreCompleteStableAndUnique() {
        List<String> options = TimeZoneOptions.all();
        assertTrue(options.size() > 500);
        assertEquals(options.size(), new HashSet<>(options).size());
        assertEquals("Asia/Shanghai", options.get(0));
        assertTrue(options.containsAll(List.of("Asia/Hong_Kong", "Europe/London", "America/New_York", "UTC")));
        assertFalse(options.contains("Asia/Beijing"));
    }

    @Test void renderedFormContractsUseCorrectNamesValuesAndLabels() throws Exception {
        String fortune = read("src/main/webapp/WEB-INF/views/fortune-form.jsp");
        assertTrue(fortune.contains("<select id=\"language\" name=\"language\" required>"));
        assertTrue(fortune.contains("简体中文")); assertTrue(fortune.contains("English")); assertTrue(fortune.contains("日本語"));
        String register = read("src/main/webapp/WEB-INF/views/register.jsp");
        assertTrue(register.contains("items=\"${remainingTimeZones}\""));
        assertFalse(register.contains("['Asia/Hong_Kong'"));
    }

    @Test void resultUsesLocalizedBeijingTimeAndNeverAsiaBeijing() throws Exception {
        String result = read("src/main/webapp/WEB-INF/views/fortune-result.jsp");
        assertTrue(result.contains("${view.messages.htmlLang}"));
        assertFalse(result.contains("<c:choose>"));
        assertFalse(result.contains("beijingBirthTime.dateTime"));
        assertFalse(result.contains("${view.result.mock}"));
        assertFalse(result.contains("Shanghai Time"));
        assertFalse(result.matches("(?s).*<%[^@].*"));
        assertFalse(read("src/main/java/com/ee5805/oracle/time/BeijingTimeConverter.java").contains("Asia/Beijing"));
    }

    @Test void webXmlOrdersEncodingBeforeCsrfAndAuthentication() throws Exception {
        String xml = read("src/main/webapp/WEB-INF/web.xml");
        assertTrue(xml.indexOf("characterEncodingFilter") < xml.indexOf("csrfFilter"));
        assertTrue(xml.indexOf("csrfFilter") < xml.indexOf("authFilter"));
    }

    private static String read(String path) throws Exception {
        return Files.readString(Path.of(path), StandardCharsets.UTF_8);
    }
}
