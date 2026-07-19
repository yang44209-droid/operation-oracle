package com.ee5805.oracle.service;

import org.junit.jupiter.api.Test;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

class FortuneNumberCalculatorTest {
    @Test void resultIsStableAndWithinRange() {
        FortuneNumberCalculator calculator = new FortuneNumberCalculator(Clock.systemUTC());
        for (int day = 1; day <= 366; day++) {
            int number = calculator.calculate(LocalDate.of(2024, 1, 1).plusDays(day - 1), "甲子 乙丑 丙寅 丁卯");
            assertTrue(number >= 1 && number <= 96);
            assertEquals(number, calculator.calculate(LocalDate.of(2024, 1, 1).plusDays(day - 1), "甲子 乙丑 丙寅 丁卯"));
        }
    }
    @Test void normalizesWhitespaceAndSupportsUnicode() {
        FortuneNumberCalculator calculator = new FortuneNumberCalculator(Clock.systemUTC());
        assertEquals(calculator.calculate(LocalDate.of(2025, 2, 3), "甲子 乙丑 丙寅 丁卯"),
                     calculator.calculate(LocalDate.of(2025, 2, 3), " 甲子\t乙丑\n丙寅  丁卯 "));
    }
    @Test void injectedClockControlsDate() {
        Clock fixed = Clock.fixed(Instant.parse("2025-02-03T23:30:00Z"), ZoneId.of("Asia/Shanghai"));
        FortuneNumberCalculator calculator = new FortuneNumberCalculator(fixed);
        assertEquals(calculator.calculate(LocalDate.of(2025, 2, 4), "甲子"), calculator.calculate("甲子"));
    }
    @Test void fixedUtf8Sha256Vector() {
        assertEquals(25, new FortuneNumberCalculator(Clock.systemUTC()).calculate(LocalDate.of(2025, 2, 3), "甲子 乙丑 丙寅 丁卯"));
    }
}
