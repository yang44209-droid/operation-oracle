package com.ee5805.oracle.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {
    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    void verifiesCorrectPassword() {
        String hash = hasher.hash("correct horse".toCharArray());
        assertTrue(hasher.verify("correct horse".toCharArray(), hash));
    }

    @Test
    void rejectsWrongPassword() {
        String hash = hasher.hash("correct horse".toCharArray());
        assertFalse(hasher.verify("wrong password".toCharArray(), hash));
    }

    @Test
    void samePasswordProducesDifferentValidHashes() {
        String first = hasher.hash("same password".toCharArray());
        String second = hasher.hash("same password".toCharArray());
        assertNotEquals(first, second);
        assertTrue(hasher.verify("same password".toCharArray(), first));
        assertTrue(hasher.verify("same password".toCharArray(), second));
    }

    @Test
    void malformedHashFailsSafely() {
        assertFalse(hasher.verify("anything".toCharArray(), "pbkdf2_sha256$bad$%%%$%%%"));
        assertFalse(hasher.verify("anything".toCharArray(), null));
    }
}
