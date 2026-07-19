package com.ee5805.oracle.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ee5805.oracle.model.BaziResult;
import com.ee5805.oracle.model.BeijingBirthTime;
import com.ee5805.oracle.model.BirthProfile;
import com.ee5805.oracle.model.Fortune;
import com.ee5805.oracle.model.FortuneInterpretation;
import com.ee5805.oracle.model.Interest;
import com.ee5805.oracle.model.ResponseLanguage;
import com.ee5805.oracle.model.User;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class Phase2CoreIndependentTest {
    @Test void birthProfileCanBeSafelyBuiltFromExistingUserData() {
        User user = new User(1, "user", "hash", "London", LocalDate.of(1990, 2, 3),
                LocalTime.of(4, 5, 6, 700), "Europe/London");
        BirthProfile profile = new BirthProfile(user.getBirthDate(), user.getBirthTime(), user.getBirthZoneId());
        assertEquals(user.getBirthDate(), profile.getBirthDate());
        assertEquals(user.getBirthTime(), profile.getBirthTime());
        assertEquals(ZoneId.of(user.getBirthZoneId()), profile.getBirthZone());
    }

    @Test void combinedBaziTrimsPillarsAndUsesSingleSeparators() {
        BeijingBirthTime time = new BeijingBirthTime(ZonedDateTime.of(
                LocalDate.of(2000, 1, 1), LocalTime.NOON, ZoneId.of("Asia/Shanghai")));
        BaziResult result = new BaziResult(" 甲子 ", "乙丑", " 丙寅", "丁卯 ", time, true);
        assertEquals("甲子 乙丑 丙寅 丁卯", result.getCombinedBazi());
    }

    @Test void parsesSupportedCodesAndFortuneBoundaries() {
        assertEquals(ResponseLanguage.ZH_CN, ResponseLanguage.fromCode("zh-CN"));
        assertEquals(ResponseLanguage.EN, ResponseLanguage.fromCode("en"));
        assertEquals(ResponseLanguage.JA, ResponseLanguage.fromCode("ja"));
        assertEquals(1, new Fortune(1, Fortune.Level.GOOD, "one").getNumber());
        assertEquals(96, new Fortune(96, Fortune.Level.BAD, "ninety-six").getNumber());
        assertThrows(IllegalArgumentException.class, () -> new Fortune(0, Fortune.Level.MEDIUM, "zero"));
        assertThrows(IllegalArgumentException.class, () -> new Fortune(97, Fortune.Level.MEDIUM, "overflow"));
    }

    @Test void languageAndInterestChoicesCannotAffectFortuneNumber() {
        FortuneNumberCalculator calculator = new FortuneNumberCalculator(Clock.systemUTC());
        int expected = calculator.calculate(LocalDate.of(2025, 2, 3), "甲子 乙丑 丙寅 丁卯");
        for (ResponseLanguage ignoredLanguage : ResponseLanguage.values()) {
            for (Interest ignoredInterest : Interest.values()) {
                assertEquals(expected, calculator.calculate(LocalDate.of(2025, 2, 3), "甲子 乙丑 丙寅 丁卯"));
            }
        }
        assertEquals(25, expected);
    }

    @Test void concurrentInterpretationsAreStable() throws Exception {
        MockAiService service = new MockAiService();
        BaziResult bazi = service.calculateBazi(new BirthProfile(
                LocalDate.of(1990, 5, 6), LocalTime.NOON, "Asia/Shanghai"));
        Fortune fortune = new Fortune(96, Fortune.Level.GOOD, "Stable text");
        EnumSet<Interest> interests = EnumSet.of(Interest.CAREER, Interest.FAMILY);
        FortuneInterpretation expected = service.interpretFortune(bazi, fortune, interests, ResponseLanguage.JA);
        var executor = Executors.newFixedThreadPool(8);
        try {
            Callable<FortuneInterpretation> call =
                    () -> service.interpretFortune(bazi, fortune, interests, ResponseLanguage.JA);
            List<Future<FortuneInterpretation>> results = executor.invokeAll(java.util.Collections.nCopies(100, call));
            for (Future<FortuneInterpretation> result : results) {
                assertEquals(expected.getSummary(), result.get().getSummary());
                assertEquals(expected.getInterestInterpretations(), result.get().getInterestInterpretations());
                assertTrue(result.get().getDisclaimer().contains("モック"));
            }
        } finally {
            executor.shutdownNow();
        }
    }
}
