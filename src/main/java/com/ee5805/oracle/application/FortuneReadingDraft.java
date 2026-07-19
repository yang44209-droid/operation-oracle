package com.ee5805.oracle.application;

import com.ee5805.oracle.model.FortuneInterpretation;
import com.ee5805.oracle.model.Interest;
import com.ee5805.oracle.model.ResponseLanguage;
import com.ee5805.oracle.service.FortuneNumberCalculator;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

public final class FortuneReadingDraft {
    private final long userId;
    private final int fortuneId;
    private final Set<Interest> interests;
    private final ResponseLanguage responseLanguage;
    private final String baziSnapshot;
    private final FortuneInterpretation interpretationSnapshot;
    private final boolean mock;
    private final LocalDate generatedDate;
    private final Instant generatedAt;

    public FortuneReadingDraft(long userId, int fortuneId, Set<Interest> interests,
                               ResponseLanguage responseLanguage, String baziSnapshot,
                               FortuneInterpretation interpretationSnapshot, boolean mock,
                               LocalDate generatedDate, Instant generatedAt) {
        if (userId <= 0) throw new IllegalArgumentException("userId must be positive");
        if (fortuneId < 1 || fortuneId > 96) throw new IllegalArgumentException("fortuneId must be between 1 and 96");
        this.userId = userId;
        this.fortuneId = fortuneId;
        Objects.requireNonNull(interests, "interests");
        if (interests.isEmpty()) throw new IllegalArgumentException("at least one interest is required");
        this.interests = Collections.unmodifiableSet(EnumSet.copyOf(interests));
        this.responseLanguage = Objects.requireNonNull(responseLanguage, "responseLanguage");
        this.baziSnapshot = FortuneNumberCalculator.normalizeBazi(requireText(baziSnapshot, "baziSnapshot"));
        this.interpretationSnapshot = Objects.requireNonNull(interpretationSnapshot, "interpretationSnapshot");
        if (interpretationSnapshot.getLanguage() != responseLanguage) {
            throw new IllegalArgumentException("interpretation language does not match request");
        }
        if (!interpretationSnapshot.getInterestInterpretations().keySet().equals(this.interests)) {
            throw new IllegalArgumentException("interpretation interests do not match request");
        }
        this.mock = mock;
        this.generatedDate = Objects.requireNonNull(generatedDate, "generatedDate");
        this.generatedAt = Objects.requireNonNull(generatedAt, "generatedAt");
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        String trimmed = value.trim();
        if (trimmed.isEmpty()) throw new IllegalArgumentException(name + " must not be blank");
        return trimmed;
    }

    public long getUserId() { return userId; }
    public int getFortuneId() { return fortuneId; }
    public Set<Interest> getInterests() { return interests; }
    public ResponseLanguage getResponseLanguage() { return responseLanguage; }
    public String getBaziSnapshot() { return baziSnapshot; }
    public FortuneInterpretation getInterpretationSnapshot() { return interpretationSnapshot; }
    public boolean isMock() { return mock; }
    public LocalDate getGeneratedDate() { return generatedDate; }
    public Instant getGeneratedAt() { return generatedAt; }
}
