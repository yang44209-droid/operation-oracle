package com.ee5805.oracle.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;

public final class FortuneNumberCalculator {
    private final Clock clock;
    public FortuneNumberCalculator(Clock clock) { this.clock = Objects.requireNonNull(clock, "Clock is required"); }
    public FortuneNumberCalculator() { this(Clock.systemDefaultZone()); }

    public int calculate(String bazi) { return calculate(LocalDate.now(clock), bazi); }

    public int calculate(LocalDate date, String bazi) {
        Objects.requireNonNull(date, "Date is required");
        String normalized = normalizeBazi(bazi);
        byte[] digest = sha256(date + "|" + normalized);
        int unsignedFirstTwoBytes = ((digest[0] & 0xff) << 8) | (digest[1] & 0xff);
        return unsignedFirstTwoBytes % 96 + 1;
    }

    public static String normalizeBazi(String bazi) {
        if (bazi == null || bazi.trim().isEmpty()) throw new IllegalArgumentException("Bazi is required");
        return bazi.trim().replaceAll("\\s+", " ");
    }

    private static byte[] sha256(String value) {
        try { return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException("SHA-256 is unavailable", e); }
    }
}
