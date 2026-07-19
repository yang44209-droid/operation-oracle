package com.ee5805.oracle.validation;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class RegistrationValidatorTest {
    private final RegistrationValidator validator = new RegistrationValidator();

    @Test
    void acceptsValidInput() {
        assertTrue(validate("oracle_user", "password1", "password1", "Hong Kong",
                "2000-01-02", "13:45", "Asia/Hong_Kong").isEmpty());
    }

    @Test
    void rejectsEmptyUsername() {
        assertTrue(validWith("", "password1", "password1", "2000-01-02", "Asia/Hong_Kong")
                .containsKey("username"));
    }

    @Test
    void rejectsWeakPassword() {
        assertTrue(validWith("oracle_user", "short", "short", "2000-01-02", "Asia/Hong_Kong")
                .containsKey("password"));
    }

    @Test
    void rejectsMismatchedPasswords() {
        assertTrue(validWith("oracle_user", "password1", "password2", "2000-01-02", "Asia/Hong_Kong")
                .containsKey("confirmPassword"));
    }

    @Test
    void rejectsInvalidDate() {
        assertTrue(validWith("oracle_user", "password1", "password1", "not-a-date", "Asia/Hong_Kong")
                .containsKey("birthDate"));
    }

    @Test
    void rejectsInvalidIanaZone() {
        assertTrue(validWith("oracle_user", "password1", "password1", "2000-01-02", "HongKong")
                .containsKey("birthZoneId"));
    }

    @Test
    void rejectsNonexistentAsiaBeijingAlias() {
        assertTrue(validWith("oracle_user", "password1", "password1", "2000-01-02", "Asia/Beijing")
                .containsKey("birthZoneId"));
    }

    private Map<String, String> validWith(String username, String password, String confirmation,
                                          String date, String zone) {
        return validate(username, password, confirmation, "Hong Kong", date, "13:45", zone);
    }

    private Map<String, String> validate(String username, String password, String confirmation,
                                         String place, String date, String time, String zone) {
        return validator.validate(new RegistrationData(username, password, confirmation, place, date, time, zone));
    }
}
