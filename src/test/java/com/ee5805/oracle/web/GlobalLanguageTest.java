package com.ee5805.oracle.web;

import static org.junit.jupiter.api.Assertions.*;
import com.ee5805.oracle.model.ResponseLanguage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

class GlobalLanguageTest {
    @Test void strictlyParsesOnlySupportedLanguageCodes() {
        assertEquals(ResponseLanguage.ZH_CN, LanguageServlet.strictLanguage("zh-CN"));
        assertEquals(ResponseLanguage.EN, LanguageServlet.strictLanguage("en"));
        assertEquals(ResponseLanguage.JA, LanguageServlet.strictLanguage("ja"));
        assertThrows(IllegalArgumentException.class, () -> LanguageServlet.strictLanguage("EN"));
        assertThrows(IllegalArgumentException.class, () -> LanguageServlet.strictLanguage(null));
    }
    @Test void centralMessagesLocalizeDashboardAndFortuneForm() {
        UiMessages zh=UiMessages.forLanguage(ResponseLanguage.ZH_CN), en=UiMessages.forLanguage(ResponseLanguage.EN), ja=UiMessages.forLanguage(ResponseLanguage.JA);
        assertEquals("主页",zh.get("dashboard.title")); assertEquals("Generate Fortune",en.get("dashboard.generate"));
        assertEquals("おみくじを引く",ja.get("fortune.title")); assertEquals("事业",zh.getInterestLabel("career"));
        assertEquals("Career",en.getInterestLabel("career")); assertEquals("仕事",ja.getInterestLabel("career"));
    }
    @Test void everyPrimaryPageIncludesGlobalSwitcherAndDynamicLanguage() throws Exception {
        for(String page:new String[]{"dashboard.jsp","fortune-form.jsp","fortune-result.jsp","login.jsp","register.jsp","error.jsp"}){
            String source=new String(Files.readAllBytes(Paths.get("src/main/webapp/WEB-INF/views",page)),StandardCharsets.UTF_8);
            assertTrue(source.contains("language-switcher.jspf"),page);
            assertTrue(source.contains("ui.htmlLang")||source.contains("view.messages.htmlLang"),page);
        }
        String index=new String(Files.readAllBytes(Paths.get("src/main/webapp/index.jsp")),StandardCharsets.UTF_8);
        assertTrue(index.contains("language-switcher.jspf")); assertTrue(index.contains("ui.htmlLang"));
    }
    @Test void filterOrderPlacesUiLanguageBeforeSecurityParameterReaders() throws Exception {
        String xml=new String(Files.readAllBytes(Paths.get("src/main/webapp/WEB-INF/web.xml")),StandardCharsets.UTF_8);
        assertTrue(xml.indexOf("characterEncodingFilter")<xml.indexOf("uiLanguageFilter"));
        assertTrue(xml.indexOf("uiLanguageFilter")<xml.indexOf("csrfFilter"));
    }
}
