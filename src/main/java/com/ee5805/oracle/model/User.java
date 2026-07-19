package com.ee5805.oracle.model;

import java.time.LocalDate;
import java.time.LocalTime;

public final class User {
    private final long userId;
    private final String username;
    private final String passwordHash;
    private final String birthPlace;
    private final LocalDate birthDate;
    private final LocalTime birthTime;
    private final String birthZoneId;

    public User(long userId, String username, String passwordHash, String birthPlace,
                LocalDate birthDate, LocalTime birthTime, String birthZoneId) {
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.birthPlace = birthPlace;
        this.birthDate = birthDate;
        this.birthTime = birthTime;
        this.birthZoneId = birthZoneId;
    }

    public long getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getBirthPlace() { return birthPlace; }
    public LocalDate getBirthDate() { return birthDate; }
    public LocalTime getBirthTime() { return birthTime; }
    public String getBirthZoneId() { return birthZoneId; }
}
