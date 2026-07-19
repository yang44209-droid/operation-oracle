package com.ee5805.oracle.validation;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

public final class RegistrationValidator {
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_.-]{3,50}");

    public Map<String, String> validate(RegistrationData data) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (!USERNAME.matcher(data.getUsername()).matches()) {
            errors.put("username", "Use 3-50 letters, numbers, dots, hyphens or underscores.");
        }
        if (data.getPassword().length() < 8) {
            errors.put("password", "Password must contain at least 8 characters.");
        }
        if (!data.getPassword().equals(data.getConfirmPassword())) {
            errors.put("confirmPassword", "Passwords do not match.");
        }
        if (data.getBirthPlace().isBlank() || data.getBirthPlace().length() > 150) {
            errors.put("birthPlace", "Birth place is required and must be at most 150 characters.");
        }
        validateDate(data.getBirthDate(), errors);
        validateTime(data.getBirthTime(), errors);
        validateZone(data.getBirthZoneId(), errors);
        return errors;
    }

    private void validateDate(String value, Map<String, String> errors) {
        try {
            LocalDate date = LocalDate.parse(value);
            if (date.isAfter(LocalDate.now())) {
                errors.put("birthDate", "Birth date cannot be in the future.");
            }
        } catch (DateTimeException exception) {
            errors.put("birthDate", "Enter a valid birth date.");
        }
    }

    private void validateTime(String value, Map<String, String> errors) {
        try {
            LocalTime.parse(value);
        } catch (DateTimeException exception) {
            errors.put("birthTime", "Enter a valid birth time.");
        }
    }

    private void validateZone(String value, Map<String, String> errors) {
        try {
            ZoneId.of(value);
        } catch (DateTimeException exception) {
            errors.put("birthZoneId", "Select a valid IANA time zone.");
        }
    }
}
