package com.ee5805.oracle.application;

import com.ee5805.oracle.model.BaziResult;
import com.ee5805.oracle.model.Fortune;
import com.ee5805.oracle.model.FortuneInterpretation;
import com.ee5805.oracle.model.Interest;
import com.ee5805.oracle.model.ResponseLanguage;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

public final class GenerateFortuneResult {
    private final BaziResult baziResult;
    private final Fortune fortune;
    private final FortuneInterpretation interpretation;
    private final Set<Interest> interests;
    private final ResponseLanguage responseLanguage;
    private final LocalDate generatedDate;
    private final Instant generatedAt;
    private final boolean mock;

    public GenerateFortuneResult(BaziResult baziResult, Fortune fortune,
                                 FortuneInterpretation interpretation, Set<Interest> interests,
                                 ResponseLanguage responseLanguage, LocalDate generatedDate,
                                 Instant generatedAt, boolean mock) {
        this.baziResult = Objects.requireNonNull(baziResult, "baziResult");
        this.fortune = Objects.requireNonNull(fortune, "fortune");
        this.interpretation = Objects.requireNonNull(interpretation, "interpretation");
        this.interests = immutableInterests(interests);
        this.responseLanguage = Objects.requireNonNull(responseLanguage, "responseLanguage");
        this.generatedDate = Objects.requireNonNull(generatedDate, "generatedDate");
        this.generatedAt = Objects.requireNonNull(generatedAt, "generatedAt");
        if (interpretation.getLanguage() != responseLanguage) {
            throw new IllegalArgumentException("interpretation language does not match request");
        }
        if (!interpretation.getInterestInterpretations().keySet().equals(this.interests)) {
            throw new IllegalArgumentException("interpretation interests do not match request");
        }
        if (mock != baziResult.isMock()) {
            throw new IllegalArgumentException("mock flag does not match BaZi result");
        }
        this.mock = mock;
    }

    private static Set<Interest> immutableInterests(Set<Interest> interests) {
        Objects.requireNonNull(interests, "interests");
        if (interests.isEmpty()) {
            throw new IllegalArgumentException("at least one interest is required");
        }
        return Collections.unmodifiableSet(EnumSet.copyOf(interests));
    }

    public BaziResult getBaziResult() { return baziResult; }
    public Fortune getFortune() { return fortune; }
    public FortuneInterpretation getInterpretation() { return interpretation; }
    public Set<Interest> getInterests() { return interests; }
    public ResponseLanguage getResponseLanguage() { return responseLanguage; }
    public LocalDate getGeneratedDate() { return generatedDate; }
    public Instant getGeneratedAt() { return generatedAt; }
    public boolean isMock() { return mock; }
}
