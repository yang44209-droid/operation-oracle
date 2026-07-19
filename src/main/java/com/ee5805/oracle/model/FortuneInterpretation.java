package com.ee5805.oracle.model;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

public final class FortuneInterpretation {
    private final String summary;
    private final Map<Interest, String> interestInterpretations;
    private final String practicalAdvice;
    private final String disclaimer;
    private final ResponseLanguage language;

    public FortuneInterpretation(String summary, Map<Interest, String> interpretations,
                                 String practicalAdvice, String disclaimer, ResponseLanguage language) {
        this.summary = required(summary, "Summary");
        if (interpretations == null || interpretations.isEmpty()) {
            throw new IllegalArgumentException("At least one interest interpretation is required");
        }
        EnumMap<Interest, String> copy = new EnumMap<>(Interest.class);
        interpretations.forEach((key, value) -> copy.put(key, required(value, "Interest interpretation")));
        this.interestInterpretations = Collections.unmodifiableMap(copy);
        this.practicalAdvice = required(practicalAdvice, "Practical advice");
        this.disclaimer = required(disclaimer, "Disclaimer");
        if (language == null) throw new IllegalArgumentException("Language is required");
        this.language = language;
    }
    private static String required(String value, String name) {
        if (value == null || value.trim().isEmpty()) throw new IllegalArgumentException(name + " is required");
        return value.trim();
    }
    public String getSummary() { return summary; }
    public Map<Interest, String> getInterestInterpretations() { return interestInterpretations; }
    public String getPracticalAdvice() { return practicalAdvice; }
    public String getDisclaimer() { return disclaimer; }
    public ResponseLanguage getLanguage() { return language; }
}
