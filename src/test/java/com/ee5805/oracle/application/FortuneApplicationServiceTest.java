package com.ee5805.oracle.application;

import com.ee5805.oracle.application.port.FortuneCatalog;
import com.ee5805.oracle.application.port.FortuneReadingSink;
import com.ee5805.oracle.model.*;
import com.ee5805.oracle.service.AiService;
import com.ee5805.oracle.service.FortuneNumberCalculator;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FortuneApplicationServiceTest {
    private static final Instant NOW = Instant.parse("2025-02-03T23:30:00Z");
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    @Test
    void orchestratesExactlyOnceInOrderAndUsesOneTimeSnapshot() {
        AiService ai = mock(AiService.class);
        FortuneNumberCalculator calculator = mock(FortuneNumberCalculator.class);
        FortuneCatalog catalog = mock(FortuneCatalog.class);
        FortuneReadingSink sink = mock(FortuneReadingSink.class);
        BaziResult bazi = bazi();
        Fortune fortune = fortune(25);
        FortuneInterpretation interpretation = interpretation(ResponseLanguage.ZH_CN, Interest.CAREER);
        when(ai.calculateBazi(any())).thenReturn(bazi);
        when(calculator.calculate(LocalDate.of(2025, 2, 4), "甲子 乙丑 丙寅 丁卯")).thenReturn(25);
        when(catalog.findById(25)).thenReturn(Optional.of(fortune));
        when(ai.interpretFortune(eq(bazi), eq(fortune), anySet(), eq(ResponseLanguage.ZH_CN)))
                .thenReturn(interpretation);
        CountingClock clock = new CountingClock(NOW, ZONE);

        GenerateFortuneResult result = service(ai, calculator, catalog, sink, clock)
                .generate(command(7, ResponseLanguage.ZH_CN, Interest.CAREER));

        assertSame(bazi, result.getBaziResult());
        assertSame(fortune, result.getFortune());
        assertSame(interpretation, result.getInterpretation());
        assertEquals(LocalDate.of(2025, 2, 4), result.getGeneratedDate());
        assertEquals(NOW, result.getGeneratedAt());
        assertTrue(result.isMock());
        assertEquals(1, clock.instantCalls.get());

        InOrder order = inOrder(ai, calculator, catalog, sink);
        order.verify(ai).calculateBazi(any());
        order.verify(calculator).calculate(LocalDate.of(2025, 2, 4), "甲子 乙丑 丙寅 丁卯");
        order.verify(catalog).findById(25);
        order.verify(ai).interpretFortune(eq(bazi), eq(fortune), anySet(), eq(ResponseLanguage.ZH_CN));
        order.verify(sink).save(argThat(draft ->
                draft.getUserId() == 7 && draft.getFortuneId() == 25
                        && draft.getGeneratedAt().equals(NOW)
                        && draft.getGeneratedDate().equals(LocalDate.of(2025, 2, 4))
                        && draft.getBaziSnapshot().equals("甲子 乙丑 丙寅 丁卯")
                        && draft.isMock()));
        order.verifyNoMoreInteractions();
    }

    @Test
    void missingFortuneStopsBeforeInterpretationAndSave() {
        AiService ai = mock(AiService.class);
        FortuneNumberCalculator calculator = mock(FortuneNumberCalculator.class);
        FortuneCatalog catalog = mock(FortuneCatalog.class);
        FortuneReadingSink sink = mock(FortuneReadingSink.class);
        when(ai.calculateBazi(any())).thenReturn(bazi());
        when(calculator.calculate(any(), anyString())).thenReturn(96);
        when(catalog.findById(96)).thenReturn(Optional.empty());

        FortuneNotFoundException error = assertThrows(FortuneNotFoundException.class,
                () -> service(ai, calculator, catalog, sink, Clock.fixed(NOW, ZONE))
                        .generate(command(1, ResponseLanguage.EN, Interest.HEALTH)));

        assertEquals(96, error.getFortuneId());
        verify(ai, never()).interpretFortune(any(), any(), anySet(), any());
        verifyNoInteractions(sink);
    }

    @Test
    void invalidCalculatedIdStopsBeforeCatalogLookup() {
        AiService ai = mock(AiService.class);
        FortuneNumberCalculator calculator = mock(FortuneNumberCalculator.class);
        FortuneCatalog catalog = mock(FortuneCatalog.class);
        FortuneReadingSink sink = mock(FortuneReadingSink.class);
        when(ai.calculateBazi(any())).thenReturn(bazi());
        when(calculator.calculate(any(), anyString())).thenReturn(0);

        assertThrows(IllegalStateException.class,
                () -> service(ai, calculator, catalog, sink, Clock.fixed(NOW, ZONE))
                        .generate(command(1, ResponseLanguage.EN, Interest.HEALTH)));
        verifyNoInteractions(catalog, sink);
        verify(ai, never()).interpretFortune(any(), any(), anySet(), any());
    }

    @Test
    void mismatchedCatalogIdStopsBeforeInterpretationAndSave() {
        AiService ai = mock(AiService.class);
        FortuneNumberCalculator calculator = mock(FortuneNumberCalculator.class);
        FortuneCatalog catalog = mock(FortuneCatalog.class);
        FortuneReadingSink sink = mock(FortuneReadingSink.class);
        when(ai.calculateBazi(any())).thenReturn(bazi());
        when(calculator.calculate(any(), anyString())).thenReturn(1);
        when(catalog.findById(1)).thenReturn(Optional.of(fortune(96)));

        assertThrows(IllegalStateException.class,
                () -> service(ai, calculator, catalog, sink, Clock.fixed(NOW, ZONE))
                        .generate(command(1, ResponseLanguage.EN, Interest.HEALTH)));
        verify(ai, never()).interpretFortune(any(), any(), anySet(), any());
        verifyNoInteractions(sink);
    }

    @Test
    void baziFailureIsNotDisguisedAndStopsAllLaterWork() {
        AiService ai = mock(AiService.class);
        FortuneNumberCalculator calculator = mock(FortuneNumberCalculator.class);
        FortuneCatalog catalog = mock(FortuneCatalog.class);
        FortuneReadingSink sink = mock(FortuneReadingSink.class);
        IllegalStateException cause = new IllegalStateException("bazi unavailable");
        when(ai.calculateBazi(any())).thenThrow(cause);

        assertSame(cause, assertThrows(IllegalStateException.class,
                () -> service(ai, calculator, catalog, sink, Clock.fixed(NOW, ZONE))
                        .generate(command(1, ResponseLanguage.EN, Interest.HEALTH))));
        verifyNoInteractions(calculator, catalog, sink);
    }

    @Test
    void interpretationFailurePreventsSave() {
        Fixture fixture = fixture(1);
        IllegalStateException cause = new IllegalStateException("interpretation unavailable");
        doThrow(cause).when(fixture.ai).interpretFortune(any(), any(), anySet(), any());

        assertSame(cause, assertThrows(IllegalStateException.class,
                () -> fixture.service.generate(command(1, ResponseLanguage.EN, Interest.WEALTH))));
        verifyNoInteractions(fixture.sink);
    }

    @Test
    void sinkFailureIsPropagatedAndNeverReportedAsSuccess() {
        Fixture fixture = fixture(1);
        IllegalStateException cause = new IllegalStateException("sink unavailable");
        doThrow(cause).when(fixture.sink).save(any());

        assertSame(cause, assertThrows(IllegalStateException.class,
                () -> fixture.service.generate(command(1, ResponseLanguage.EN, Interest.WEALTH))));
        verify(fixture.sink, times(1)).save(any());
    }

    @Test
    void rejectsInvalidCommandsAndProtectsCollections() {
        BirthProfile profile = profile();
        assertThrows(IllegalArgumentException.class,
                () -> new GenerateFortuneCommand(0, profile, EnumSet.of(Interest.CAREER), ResponseLanguage.EN));
        assertThrows(IllegalArgumentException.class,
                () -> new GenerateFortuneCommand(-1, profile, EnumSet.of(Interest.CAREER), ResponseLanguage.EN));
        assertThrows(NullPointerException.class,
                () -> new GenerateFortuneCommand(1, null, EnumSet.of(Interest.CAREER), ResponseLanguage.EN));
        assertThrows(NullPointerException.class,
                () -> new GenerateFortuneCommand(1, profile, EnumSet.of(Interest.CAREER), null));
        assertThrows(IllegalArgumentException.class,
                () -> new GenerateFortuneCommand(1, profile, Collections.emptySet(), ResponseLanguage.EN));
        assertThrows(NullPointerException.class,
                () -> new GenerateFortuneCommand(1, profile, null, ResponseLanguage.EN));
        Set<Interest> withNull = new HashSet<>();
        withNull.add(Interest.CAREER);
        withNull.add(null);
        assertThrows(NullPointerException.class,
                () -> new GenerateFortuneCommand(1, profile, withNull, ResponseLanguage.EN));

        EnumSet<Interest> mutable = EnumSet.of(Interest.CAREER);
        GenerateFortuneCommand command = new GenerateFortuneCommand(1, profile, mutable, ResponseLanguage.EN);
        mutable.add(Interest.HEALTH);
        assertEquals(EnumSet.of(Interest.CAREER), command.getInterests());
        assertThrows(UnsupportedOperationException.class,
                () -> command.getInterests().add(Interest.HEALTH));
    }

    @Test
    void draftAndResultAreImmutableSnapshots() {
        EnumSet<Interest> interests = EnumSet.of(Interest.FAMILY);
        FortuneInterpretation interpretation = interpretation(ResponseLanguage.JA, Interest.FAMILY);
        FortuneReadingDraft draft = new FortuneReadingDraft(3, 1, interests, ResponseLanguage.JA,
                " 甲子   乙丑 ", interpretation, true, LocalDate.of(2025, 1, 1), NOW);
        GenerateFortuneResult result = new GenerateFortuneResult(bazi(), fortune(1), interpretation,
                interests, ResponseLanguage.JA, LocalDate.of(2025, 1, 1), NOW, true);
        interests.add(Interest.ROMANCE);

        assertEquals(EnumSet.of(Interest.FAMILY), draft.getInterests());
        assertEquals(EnumSet.of(Interest.FAMILY), result.getInterests());
        assertEquals("甲子 乙丑", draft.getBaziSnapshot());
        assertThrows(UnsupportedOperationException.class, () -> draft.getInterests().clear());
        assertThrows(UnsupportedOperationException.class, () -> result.getInterests().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> result.getInterpretation().getInterestInterpretations().clear());
    }

    @Test
    void concurrentCallsHaveIndependentDeterministicDrafts() throws Exception {
        AiService ai = new com.ee5805.oracle.service.MockAiService();
        Clock clock = Clock.fixed(NOW, ZONE);
        FortuneNumberCalculator calculator = new FortuneNumberCalculator(clock);
        FortuneCatalog catalog = id -> Optional.of(fortune(id));
        ConcurrentLinkedQueue<FortuneReadingDraft> drafts = new ConcurrentLinkedQueue<>();
        FortuneApplicationService service = service(ai, calculator, catalog, drafts::add, clock);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Callable<GenerateFortuneResult>> tasks = new ArrayList<>();
            Map<Long, Interest> expectedInterest = new HashMap<>();
            Map<Long, ResponseLanguage> expectedLanguage = new HashMap<>();
            for (int i = 1; i <= 40; i++) {
                long userId = i;
                Interest interest = Interest.values()[i % Interest.values().length];
                ResponseLanguage language = ResponseLanguage.values()[i % ResponseLanguage.values().length];
                expectedInterest.put(userId, interest);
                expectedLanguage.put(userId, language);
                tasks.add(() -> service.generate(command(userId, language, interest)));
            }
            List<Future<GenerateFortuneResult>> results = pool.invokeAll(tasks, 10, TimeUnit.SECONDS);
            for (Future<GenerateFortuneResult> result : results) {
                assertFalse(result.isCancelled());
                assertTrue(result.get().isMock());
                assertEquals(NOW, result.get().getGeneratedAt());
            }
            assertEquals(40, drafts.size());
            assertEquals(40, drafts.stream().map(FortuneReadingDraft::getUserId).distinct().count());
            assertEquals(1, drafts.stream().map(FortuneReadingDraft::getFortuneId).distinct().count());
            drafts.forEach(draft -> {
                assertEquals(EnumSet.of(expectedInterest.get(draft.getUserId())), draft.getInterests());
                assertEquals(expectedLanguage.get(draft.getUserId()), draft.getResponseLanguage());
                assertEquals(draft.getResponseLanguage(), draft.getInterpretationSnapshot().getLanguage());
            });
        } finally {
            pool.shutdownNow();
        }
    }

    private static Fixture fixture(int fortuneId) {
        AiService ai = mock(AiService.class);
        FortuneNumberCalculator calculator = mock(FortuneNumberCalculator.class);
        FortuneCatalog catalog = mock(FortuneCatalog.class);
        FortuneReadingSink sink = mock(FortuneReadingSink.class);
        BaziResult bazi = bazi();
        Fortune fortune = fortune(fortuneId);
        when(ai.calculateBazi(any())).thenReturn(bazi);
        when(calculator.calculate(any(), anyString())).thenReturn(fortuneId);
        when(catalog.findById(fortuneId)).thenReturn(Optional.of(fortune));
        when(ai.interpretFortune(any(), any(), anySet(), any()))
                .thenAnswer(invocation -> interpretation(invocation.getArgument(3),
                        invocation.<Set<Interest>>getArgument(2).iterator().next()));
        return new Fixture(ai, sink, service(ai, calculator, catalog, sink, Clock.fixed(NOW, ZONE)));
    }

    private static FortuneApplicationService service(AiService ai, FortuneNumberCalculator calculator,
            FortuneCatalog catalog, FortuneReadingSink sink, Clock clock) {
        return new FortuneApplicationService(ai, calculator, catalog, sink, clock);
    }

    private static GenerateFortuneCommand command(long userId, ResponseLanguage language, Interest interest) {
        return new GenerateFortuneCommand(userId, profile(), EnumSet.of(interest), language);
    }

    private static BirthProfile profile() {
        return new BirthProfile(LocalDate.of(1990, 4, 12), LocalTime.of(8, 30), "Asia/Tokyo");
    }

    private static BaziResult bazi() {
        return new BaziResult("甲子", "乙丑", "丙寅", "丁卯",
                new BeijingBirthTime(ZonedDateTime.of(1990, 4, 12, 7, 30, 0, 0, ZONE)), true);
    }

    private static Fortune fortune(int id) {
        return new Fortune(id, Fortune.Level.MEDIUM, "Fortune " + id);
    }

    private static FortuneInterpretation interpretation(ResponseLanguage language, Interest interest) {
        return new FortuneInterpretation("summary", Collections.singletonMap(interest, "detail"),
                "advice", "mock disclaimer", language);
    }

    private static final class Fixture {
        private final AiService ai;
        private final FortuneReadingSink sink;
        private final FortuneApplicationService service;
        private Fixture(AiService ai, FortuneReadingSink sink, FortuneApplicationService service) {
            this.ai = ai; this.sink = sink; this.service = service;
        }
    }

    private static final class CountingClock extends Clock {
        private final Instant instant;
        private final ZoneId zone;
        private final AtomicInteger instantCalls = new AtomicInteger();
        private CountingClock(Instant instant, ZoneId zone) { this.instant = instant; this.zone = zone; }
        @Override public ZoneId getZone() { return zone; }
        @Override public Clock withZone(ZoneId newZone) { return new CountingClock(instant, newZone); }
        @Override public Instant instant() { instantCalls.incrementAndGet(); return instant; }
    }
}
