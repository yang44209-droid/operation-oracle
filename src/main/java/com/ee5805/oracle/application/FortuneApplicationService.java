package com.ee5805.oracle.application;

import com.ee5805.oracle.application.port.FortuneCatalog;
import com.ee5805.oracle.application.port.FortuneReadingSink;
import com.ee5805.oracle.model.BaziResult;
import com.ee5805.oracle.model.Fortune;
import com.ee5805.oracle.model.FortuneInterpretation;
import com.ee5805.oracle.service.AiService;
import com.ee5805.oracle.service.FortuneNumberCalculator;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

public final class FortuneApplicationService {
    private final AiService aiService;
    private final FortuneNumberCalculator fortuneNumberCalculator;
    private final FortuneCatalog fortuneCatalog;
    private final FortuneReadingSink fortuneReadingSink;
    private final Clock clock;

    public FortuneApplicationService(AiService aiService,
                                     FortuneNumberCalculator fortuneNumberCalculator,
                                     FortuneCatalog fortuneCatalog,
                                     FortuneReadingSink fortuneReadingSink,
                                     Clock clock) {
        this.aiService = Objects.requireNonNull(aiService, "aiService");
        this.fortuneNumberCalculator = Objects.requireNonNull(fortuneNumberCalculator, "fortuneNumberCalculator");
        this.fortuneCatalog = Objects.requireNonNull(fortuneCatalog, "fortuneCatalog");
        this.fortuneReadingSink = Objects.requireNonNull(fortuneReadingSink, "fortuneReadingSink");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public GenerateFortuneResult generate(GenerateFortuneCommand command) {
        Objects.requireNonNull(command, "command");

        Instant generatedAt = clock.instant();
        LocalDate generatedDate = generatedAt.atZone(clock.getZone()).toLocalDate();
        BaziResult baziResult = Objects.requireNonNull(
                aiService.calculateBazi(command.getBirthProfile()), "AI service returned no BaZi result");
        String normalizedBazi = FortuneNumberCalculator.normalizeBazi(baziResult.getCombinedBazi());
        int fortuneId = fortuneNumberCalculator.calculate(generatedDate, normalizedBazi);
        if (fortuneId < 1 || fortuneId > 96) {
            throw new IllegalStateException("fortune calculator returned an ID outside 1..96");
        }

        Fortune fortune = fortuneCatalog.findById(fortuneId)
                .orElseThrow(() -> new FortuneNotFoundException(fortuneId));
        if (fortune.getNumber() != fortuneId) {
            throw new IllegalStateException("fortune catalog returned a mismatched ID");
        }

        FortuneInterpretation interpretation = Objects.requireNonNull(
                aiService.interpretFortune(baziResult, fortune, command.getInterests(),
                        command.getResponseLanguage()),
                "AI service returned no interpretation");
        FortuneReadingDraft draft = new FortuneReadingDraft(
                command.getUserId(), fortuneId, command.getInterests(), command.getResponseLanguage(),
                normalizedBazi, interpretation, baziResult.isMock(), generatedDate, generatedAt);
        fortuneReadingSink.save(draft);

        return new GenerateFortuneResult(
                baziResult, fortune, interpretation, command.getInterests(),
                command.getResponseLanguage(), generatedDate, generatedAt, baziResult.isMock());
    }
}
