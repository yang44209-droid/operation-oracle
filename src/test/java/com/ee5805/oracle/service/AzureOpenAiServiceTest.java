package com.ee5805.oracle.service;

import static org.junit.jupiter.api.Assertions.*;
import com.ee5805.oracle.model.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import org.junit.jupiter.api.Test;

class AzureOpenAiServiceTest {
    private static BirthProfile birth() { return new BirthProfile(LocalDate.of(2000,1,2), LocalTime.of(3,4), "America/New_York"); }

    @Test void parsesValidBaziAndUsesConvertedBeijingTime() {
        FakeClient client = new FakeClient("{\"yearPillar\":\"甲子\",\"monthPillar\":\"乙丑\",\"dayPillar\":\"丙寅\",\"hourPillar\":\"丁卯\"}");
        BaziResult result = new AzureOpenAiService(client).calculateBazi(birth());
        assertEquals("甲子 乙丑 丙寅 丁卯", result.getCombinedBazi()); assertFalse(result.isMock());
        assertTrue(client.userPrompt.contains("2000-01-02T16:04")); assertTrue(client.userPrompt.contains("Asia/Shanghai"));
    }
    @Test void acceptsSingleJsonFenceButRejectsBadSchemaAndPillars() {
        assertEquals("甲子", new AzureOpenAiService(new FakeClient("```json\n{\"yearPillar\":\"甲子\",\"monthPillar\":\"乙丑\",\"dayPillar\":\"丙寅\",\"hourPillar\":\"丁卯\"}\n```" )).calculateBazi(birth()).getYearPillar());
        assertThrows(AzureAiException.class, () -> new AzureOpenAiService(new FakeClient("{\"yearPillar\":\"A子\",\"monthPillar\":\"乙丑\",\"dayPillar\":\"丙寅\",\"hourPillar\":\"丁卯\"}")).calculateBazi(birth()));
        assertThrows(AzureAiException.class, () -> new AzureOpenAiService(new FakeClient("text {\"yearPillar\":\"甲子\"}")).calculateBazi(birth()));
    }
    @Test void normalizesOnlyWhitelistedPillarDecorations() {
        assertPillars("庚辰", "庚辰", "庚辰", "庚辰", "庚辰");
        assertPillars(" 庚辰 ", "庚辰", "庚辰", "庚辰", "庚辰");
        assertPillars("庚辰年", "庚辰月", "庚辰日", "庚辰时", "庚辰");
        assertPillars("庚辰年柱", "庚辰月柱", "庚辰日柱", "庚辰時柱", "庚辰");
        assertPillars("\uFEFF庚\u200B辰\u2060", "庚辰", "庚辰", "庚辰時", "庚辰");
    }
    @Test void rejectsExplanationsAlternativesAndWrongCharacters() {
        for (String invalid : new String[]{"庚辰（白蜡金）", "今年庚辰", "庚辰或辛巳", "庚辰 Dragon", "A辰", "庚A"}) {
            assertThrows(AzureAiException.class, () -> calculate(invalid, "庚辰", "庚辰", "庚辰"), invalid);
        }
    }
    @Test void validatesInterpretationInterestSetAndLiveFlag() {
        FakeClient client = new FakeClient("{\"summary\":\"A cautious overview\",\"interestInterpretations\":{\"career\":\"Take measured steps\",\"health\":\"Seek qualified care for concerns\"},\"practicalAdvice\":\"Check facts\",\"disclaimer\":\"For education and entertainment only.\"}");
        AzureOpenAiService service = new AzureOpenAiService(client);
        BaziResult bazi = new AzureOpenAiService(new FakeClient("{\"yearPillar\":\"甲子\",\"monthPillar\":\"乙丑\",\"dayPillar\":\"丙寅\",\"hourPillar\":\"丁卯\"}")).calculateBazi(birth());
        FortuneInterpretation value = service.interpretFortune(bazi, new Fortune(1, Fortune.Level.GOOD, "詩"), EnumSet.of(Interest.CAREER, Interest.HEALTH), ResponseLanguage.EN);
        assertEquals(2, value.getInterestInterpretations().size()); assertTrue(client.userPrompt.contains("career,health"));
        FakeClient extra = new FakeClient("{\"summary\":\"x\",\"interestInterpretations\":{\"career\":\"x\",\"wealth\":\"x\"},\"practicalAdvice\":\"x\",\"disclaimer\":\"education and entertainment\"}");
        assertThrows(AzureAiException.class, () -> new AzureOpenAiService(extra).interpretFortune(bazi, new Fortune(1, Fortune.Level.GOOD, "詩"), EnumSet.of(Interest.CAREER), ResponseLanguage.EN));
    }
    private static final class FakeClient implements AzureChatClient {
        private final String response; private String userPrompt;
        FakeClient(String response) { this.response=response; }
        public String complete(String system, String user, double temperature, int maxTokens) { userPrompt=user; return response; }
    }
    private static void assertPillars(String year, String month, String day, String hour, String expected) {
        BaziResult result = calculate(year, month, day, hour);
        assertEquals(expected, result.getYearPillar());
        assertEquals("庚辰", result.getMonthPillar()); assertEquals("庚辰", result.getDayPillar()); assertEquals("庚辰", result.getHourPillar());
        assertFalse(result.isMock());
    }
    private static BaziResult calculate(String year, String month, String day, String hour) {
        String json = new org.json.JSONObject().put("yearPillar", year).put("monthPillar", month)
                .put("dayPillar", day).put("hourPillar", hour).toString();
        return new AzureOpenAiService(new FakeClient(json)).calculateBazi(birth());
    }
}
