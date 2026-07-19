package com.ee5805.oracle.application;

import com.ee5805.oracle.model.BirthProfile;
import com.ee5805.oracle.model.Interest;
import com.ee5805.oracle.model.ResponseLanguage;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

public final class GenerateFortuneCommand {
    private final long userId;
    private final BirthProfile birthProfile;
    private final Set<Interest> interests;
    private final ResponseLanguage responseLanguage;

    public GenerateFortuneCommand(long userId, BirthProfile birthProfile,
                                  Set<Interest> interests, ResponseLanguage responseLanguage) {
        if (userId <= 0) {
            throw new IllegalArgumentException("userId must be positive");
        }
        this.userId = userId;
        this.birthProfile = Objects.requireNonNull(birthProfile, "birthProfile");
        this.interests = immutableInterests(interests);
        this.responseLanguage = Objects.requireNonNull(responseLanguage, "responseLanguage");
    }

    private static Set<Interest> immutableInterests(Set<Interest> interests) {
        Objects.requireNonNull(interests, "interests");
        if (interests.isEmpty()) {
            throw new IllegalArgumentException("at least one interest is required");
        }
        return Collections.unmodifiableSet(EnumSet.copyOf(interests));
    }

    public long getUserId() {
        return userId;
    }

    public BirthProfile getBirthProfile() {
        return birthProfile;
    }

    public Set<Interest> getInterests() {
        return interests;
    }

    public ResponseLanguage getResponseLanguage() {
        return responseLanguage;
    }
}
