package com.ee5805.oracle.model;

import java.util.Locale;

public enum Interest {
    ROMANCE("romance"), CAREER("career"), WEALTH("wealth"), HEALTH("health"), FAMILY("family");

    private final String code;

    Interest(String code) { this.code = code; }
    public String getCode() { return code; }

    public static Interest fromCode(String code) {
        if (code == null) throw new IllegalArgumentException("Interest code is required");
        return valueOf(code.trim().toUpperCase(Locale.ROOT));
    }
}
