package com.ee5805.oracle.web;

import static org.junit.jupiter.api.Assertions.*;
import com.ee5805.oracle.application.GenerateFortuneResult;
import com.ee5805.oracle.model.*;
import java.time.*;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FortuneResultViewModelTest {
    @Test void localizesChineseResultAndFormatsTime() {
        FortuneResultViewModel view = view(ResponseLanguage.ZH_CN, Fortune.Level.GOOD, Interest.CAREER);
        assertEquals("zh-CN", view.getMessages().getHtmlLang()); assertEquals("您的签诗结果", view.getMessages().getHeading());
        assertEquals("八字信息", view.getMessages().getBaziTitle()); assertEquals("北京时间", view.getMessages().getBeijingTimeLabel());
        assertEquals("第 34 签", view.getFortuneHeading()); assertEquals("上签（吉）", view.getCategory());
        assertEquals("事业", view.getInterests().get(0).getLabel()); assertEquals("模拟结果", view.getMockStatus());
        assertEquals("2003年6月11日 16:53", view.getBeijingTime()); assertEquals("Asia/Shanghai (UTC+08:00)", view.getZoneDisplay());
        assertFalse(view.getBeijingTime().contains("T16:53")); assertFalse(view.getBeijingTime().contains("[Asia/Shanghai]"));
    }

    @Test void localizesEnglishAndJapaneseResults() {
        FortuneResultViewModel en = view(ResponseLanguage.EN, Fortune.Level.MEDIUM, Interest.ROMANCE);
        assertEquals("en", en.getMessages().getHtmlLang()); assertEquals("Your Fortune", en.getMessages().getHeading());
        assertEquals("Fortune No. 34", en.getFortuneHeading()); assertEquals("Medium", en.getCategory());
        assertEquals("Romance", en.getInterests().get(0).getLabel()); assertEquals("11 June 2003, 16:53", en.getBeijingTime());
        FortuneResultViewModel ja = view(ResponseLanguage.JA, Fortune.Level.BAD, Interest.WEALTH);
        assertEquals("ja", ja.getMessages().getHtmlLang()); assertEquals("おみくじ結果", ja.getMessages().getHeading());
        assertEquals("おみくじ番号 34", ja.getFortuneHeading()); assertEquals("凶", ja.getCategory());
        assertEquals("金運", ja.getInterests().get(0).getLabel()); assertEquals("2003年6月11日 16:53", ja.getBeijingTime());
    }

    @Test void mapsEveryInterestWithoutChangingItsStableCode() {
        String[] zh = {"感情", "事业", "财富", "健康", "家庭"};
        int index = 0;
        for (Interest interest : Interest.values()) {
            FortuneResultViewModel view = view(ResponseLanguage.ZH_CN, Fortune.Level.MEDIUM, interest);
            assertEquals(zh[index++], view.getInterests().get(0).getLabel());
            assertTrue(Set.of("romance","career","wealth","health","family").contains(interest.getCode()));
        }
    }

    private static FortuneResultViewModel view(ResponseLanguage language, Fortune.Level level, Interest interest) {
        ZonedDateTime time = ZonedDateTime.of(2003, 6, 11, 16, 53, 0, 0, ZoneId.of("Asia/Shanghai"));
        BaziResult bazi = new BaziResult("甲子", "乙丑", "丙寅", "丁卯", new BeijingBirthTime(time), true);
        Fortune fortune = new Fortune(34, level, "中文签诗原文");
        FortuneInterpretation interpretation = new FortuneInterpretation("summary-" + language.getCode(),
                Map.of(interest, "detail-" + language.getCode()), "advice-" + language.getCode(),
                "disclaimer-" + language.getCode(), language);
        GenerateFortuneResult result = new GenerateFortuneResult(bazi, fortune, interpretation, Set.of(interest),
                language, LocalDate.of(2026, 7, 19), Instant.parse("2026-07-19T00:00:00Z"), true);
        return new FortuneResultViewModel(result);
    }
}
