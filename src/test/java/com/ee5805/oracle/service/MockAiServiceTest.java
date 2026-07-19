package com.ee5805.oracle.service;

import com.ee5805.oracle.model.*;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

class MockAiServiceTest {
    private final MockAiService service = new MockAiService();
    private final BirthProfile profile = new BirthProfile(LocalDate.of(1993, 7, 8), LocalTime.of(9, 10, 11, 12), "Europe/London");

    @Test void sameInputIsStableAndResultIsComplete() {
        BaziResult first = service.calculateBazi(profile), second = service.calculateBazi(profile);
        assertEquals(first.getCombinedBazi(), second.getCombinedBazi());
        assertAll(() -> assertFalse(first.getYearPillar().isEmpty()), () -> assertFalse(first.getMonthPillar().isEmpty()),
                  () -> assertFalse(first.getDayPillar().isEmpty()), () -> assertFalse(first.getHourPillar().isEmpty()));
        assertEquals(4, first.getCombinedBazi().split(" ").length); assertTrue(first.isMock());
    }
    @Test void differentInputProducesDifference() {
        BaziResult first = service.calculateBazi(profile);
        BaziResult other = service.calculateBazi(new BirthProfile(LocalDate.of(2001, 1, 2), LocalTime.of(22, 30), "Asia/Tokyo"));
        assertNotEquals(first.getCombinedBazi(), other.getCombinedBazi());
    }
    @Test void concurrentCallsHaveNoSharedState() throws Exception {
        String expected = service.calculateBazi(profile).getCombinedBazi();
        ExecutorService executor = Executors.newFixedThreadPool(8);
        try {
            List<Callable<String>> calls = new ArrayList<>();
            for (int i = 0; i < 100; i++) calls.add(() -> service.calculateBazi(profile).getCombinedBazi());
            for (Future<String> result : executor.invokeAll(calls)) assertEquals(expected, result.get());
        } finally { executor.shutdownNow(); }
    }
}
