package com.ee5805.oracle.service;

import com.ee5805.oracle.model.*;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class MockFortuneInterpretationTest {
    private final MockAiService service = new MockAiService();
    private final BaziResult bazi = service.calculateBazi(new BirthProfile(LocalDate.of(1990, 5, 6), LocalTime.NOON, "Asia/Shanghai"));

    @Test void allLanguagesReturnCompleteStableSelectedContent() {
        for (ResponseLanguage language : ResponseLanguage.values()) {
            Fortune fortune = new Fortune(8, Fortune.Level.MEDIUM, "Clouds part after patient observation");
            Set<Interest> selected = EnumSet.of(Interest.CAREER, Interest.FAMILY);
            FortuneInterpretation first = service.interpretFortune(bazi, fortune, selected, language);
            FortuneInterpretation second = service.interpretFortune(bazi, fortune, selected, language);
            assertAll(() -> assertFalse(first.getSummary().isEmpty()), () -> assertFalse(first.getPracticalAdvice().isEmpty()),
                      () -> assertFalse(first.getDisclaimer().isEmpty()), () -> assertEquals(selected, first.getInterestInterpretations().keySet()),
                      () -> assertEquals(first.getSummary(), second.getSummary()), () -> assertEquals(first.getInterestInterpretations(), second.getInterestInterpretations()));
        }
    }
    @Test void levelsProduceDistinctNonAbsoluteLanguage() {
        Set<String> summaries = new HashSet<>();
        for (Fortune.Level level : Fortune.Level.values()) summaries.add(service.interpretFortune(
                bazi, new Fortune(1, level, "A changing path"), Collections.emptySet(), ResponseLanguage.EN).getSummary());
        assertEquals(3, summaries.size());
        summaries.forEach(text -> { assertFalse(text.contains("guarantee")); assertFalse(text.contains("certain")); });
    }
    @Test void disclaimerAlwaysExistsEvenWithNoInterests() {
        for (Fortune.Level level : Fortune.Level.values()) assertFalse(service.interpretFortune(
                bazi, new Fortune(1, level, "Text"), Collections.emptySet(), ResponseLanguage.ZH_CN).getDisclaimer().isEmpty());
    }
}
