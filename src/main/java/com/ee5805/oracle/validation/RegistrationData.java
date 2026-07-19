package com.ee5805.oracle.validation;

import java.time.LocalDate;
import java.time.LocalTime;

public final class RegistrationData {
    private final String username;
    private final String password;
    private final String confirmPassword;
    private final String birthPlace;
    private final String birthDate;
    private final String birthTime;
    private final String birthZoneId;

    public RegistrationData(String username, String password, String confirmPassword, String birthPlace,
                            String birthDate, String birthTime, String birthZoneId) {
        this.username = clean(username);
        this.password = password == null ? "" : password;
        this.confirmPassword = confirmPassword == null ? "" : confirmPassword;
        this.birthPlace = clean(birthPlace);
        this.birthDate = clean(birthDate);
        this.birthTime = clean(birthTime);
        this.birthZoneId = clean(birthZoneId);
    }

    private static String clean(String value) { return value == null ? "" : value.trim(); }
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getConfirmPassword() { return confirmPassword; }
    public String getBirthPlace() { return birthPlace; }
    public String getBirthDate() { return birthDate; }
    public String getBirthTime() { return birthTime; }
    public String getBirthZoneId() { return birthZoneId; }
    public LocalDate parsedBirthDate() { return LocalDate.parse(birthDate); }
    public LocalTime parsedBirthTime() { return LocalTime.parse(birthTime); }
}
