package com.ee5805.oracle.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Objects;

public final class BirthProfile {
    private final LocalDate birthDate;
    private final LocalTime birthTime;
    private final ZoneId birthZone;

    public BirthProfile(LocalDate birthDate, LocalTime birthTime, String birthZoneId) {
        this(birthDate, birthTime, parseZone(birthZoneId));
    }

    public BirthProfile(LocalDate birthDate, LocalTime birthTime, ZoneId birthZone) {
        this.birthDate = Objects.requireNonNull(birthDate, "Birth date is required");
        this.birthTime = Objects.requireNonNull(birthTime, "Birth time is required");
        this.birthZone = Objects.requireNonNull(birthZone, "Birth zone is required");
    }

    private static ZoneId parseZone(String value) {
        if (value == null || value.trim().isEmpty()) throw new IllegalArgumentException("Birth zone ID is required");
        return ZoneId.of(value.trim());
    }

    public LocalDate getBirthDate() { return birthDate; }
    public LocalTime getBirthTime() { return birthTime; }
    public ZoneId getBirthZone() { return birthZone; }
}
