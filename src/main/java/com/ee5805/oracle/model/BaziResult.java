package com.ee5805.oracle.model;

import java.util.Objects;

public final class BaziResult {
    private final String yearPillar, monthPillar, dayPillar, hourPillar, combinedBazi;
    private final BeijingBirthTime beijingBirthTime;
    private final boolean mock;

    public BaziResult(String yearPillar, String monthPillar, String dayPillar, String hourPillar,
                      BeijingBirthTime beijingBirthTime, boolean mock) {
        this.yearPillar = required(yearPillar, "Year pillar");
        this.monthPillar = required(monthPillar, "Month pillar");
        this.dayPillar = required(dayPillar, "Day pillar");
        this.hourPillar = required(hourPillar, "Hour pillar");
        this.combinedBazi = String.join(" ", this.yearPillar, this.monthPillar, this.dayPillar, this.hourPillar);
        this.beijingBirthTime = Objects.requireNonNull(beijingBirthTime, "Beijing birth time is required");
        this.mock = mock;
    }

    private static String required(String value, String name) {
        if (value == null || value.trim().isEmpty()) throw new IllegalArgumentException(name + " is required");
        return value.trim();
    }
    public String getYearPillar() { return yearPillar; }
    public String getMonthPillar() { return monthPillar; }
    public String getDayPillar() { return dayPillar; }
    public String getHourPillar() { return hourPillar; }
    public String getCombinedBazi() { return combinedBazi; }
    public BeijingBirthTime getBeijingBirthTime() { return beijingBirthTime; }
    public boolean isMock() { return mock; }
}
