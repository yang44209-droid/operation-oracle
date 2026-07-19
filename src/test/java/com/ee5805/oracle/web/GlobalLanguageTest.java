package com.ee5805.oracle.web;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.ee5805.oracle.model.ResponseLanguage;
import com.ee5805.oracle.web.filter.UiLanguageFilter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

class GlobalLanguageTest {
    @Test void strictlyParsesOnlySupportedLanguageCodes() {
        assertEquals(ResponseLanguage.ZH_CN, LanguageServlet.strictLanguage("zh-CN"));
        assertEquals(ResponseLanguage.EN, LanguageServlet.strictLanguage("en"));
        assertEquals(ResponseLanguage.JA, LanguageServlet.strictLanguage("ja"));
        assertThrows(IllegalArgumentException.class, () -> LanguageServlet.strictLanguage("EN"));
        assertThrows(IllegalArgumentException.class, () -> LanguageServlet.strictLanguage(null));
    }

    @Test void centralMessagesAndNativeLanguageNamesAreExactUnicode() {
        UiMessages zh = UiMessages.forLanguage(ResponseLanguage.ZH_CN);
        UiMessages en = UiMessages.forLanguage(ResponseLanguage.EN);
        UiMessages ja = UiMessages.forLanguage(ResponseLanguage.JA);
        assertEquals("主页", zh.get("dashboard.title"));
        assertEquals("Generate Fortune", en.get("dashboard.generate"));
        assertEquals("おみくじを引く", ja.get("fortune.title"));
        assertEquals("事业", zh.getInterestLabel("career"));
        assertEquals("Career", en.getInterestLabel("career"));
        assertEquals("仕事", ja.getInterestLabel("career"));
        for (UiMessages messages : new UiMessages[]{zh, en, ja}) {
            assertEquals("简体中文", messages.get("language.zh-CN"));
            assertEquals("日本語", messages.get("language.ja"));
        }
    }

    @Test void everyPrimaryPageIncludesGlobalSwitcherAndDynamicLanguage() throws Exception {
        for (String page : new String[]{"dashboard.jsp", "fortune-form.jsp", "fortune-result.jsp", "login.jsp", "register.jsp", "error.jsp"}) {
            String source = Files.readString(Paths.get("src/main/webapp/WEB-INF/views", page), StandardCharsets.UTF_8);
            assertTrue(source.contains("language-switcher.jspf"), page);
            assertTrue(source.contains("ui.htmlLang") || source.contains("view.messages.htmlLang"), page);
        }
        String index = Files.readString(Paths.get("src/main/webapp/index.jsp"), StandardCharsets.UTF_8);
        assertTrue(index.contains("language-switcher.jspf"));
        assertTrue(index.contains("ui.htmlLang"));
    }

    @Test void filterOrderPlacesUiLanguageBeforeSecurityParameterReaders() throws Exception {
        String xml = Files.readString(Paths.get("src/main/webapp/WEB-INF/web.xml"), StandardCharsets.UTF_8);
        assertTrue(xml.indexOf("characterEncodingFilter") < xml.indexOf("uiLanguageFilter"));
        assertTrue(xml.indexOf("uiLanguageFilter") < xml.indexOf("csrfFilter"));
    }

    @Test void safeReturnRejectsExternalAndProtectedViewPaths() {
        assertEquals("/fortune", LanguageServlet.safeReturn("/fortune", true));
        assertEquals("/dashboard", LanguageServlet.safeReturn("https://evil.invalid", true));
        assertEquals("/", LanguageServlet.safeReturn("/WEB-INF/views/dashboard.jsp", false));
    }

    @Test void switchUpdatesOnlyPreferenceOnExistingAuthenticatedSession() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getParameter("language")).thenReturn("ja");
        when(request.getParameter("return")).thenReturn("/fortune");
        when(request.getContextPath()).thenReturn("/operation-oracle");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("userId")).thenReturn(17L);
        new LanguageServlet().doGet(request, response);
        verify(session).setAttribute(UiLanguageFilter.SESSION_ATTRIBUTE, ResponseLanguage.JA);
        verify(request, never()).getSession(true);
        verify(session, never()).invalidate();
        verify(response).sendRedirect("/operation-oracle/fortune");
    }

    @Test void anonymousSwitchCreatesSessionAndUsesSafeFallback() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getParameter("language")).thenReturn("en");
        when(request.getParameter("return")).thenReturn("//evil.invalid");
        when(request.getContextPath()).thenReturn("/operation-oracle");
        when(request.getSession(false)).thenReturn(null);
        when(request.getSession(true)).thenReturn(session);
        new LanguageServlet().doGet(request, response);
        verify(session).setAttribute(UiLanguageFilter.SESSION_ATTRIBUTE, ResponseLanguage.EN);
        verify(response).sendRedirect("/operation-oracle/");
    }

    @Test void switcherUsesResourceLabelsAndMarksCurrentLanguage() throws Exception {
        String source = Files.readString(Paths.get("src/main/webapp/WEB-INF/views/language-switcher.jspf"), StandardCharsets.UTF_8);
        assertTrue(source.contains("language.zh-CN"));
        assertTrue(source.contains("language.ja"));
        assertTrue(source.contains("aria-current=\"true\""));
        assertFalse(source.contains("绠€"));
        assertFalse(source.contains("鏃ユ"));
    }
}
