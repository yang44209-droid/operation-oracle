package com.ee5805.oracle.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.Objects;

public final class BeijingBirthTime {
    private final ZonedDateTime dateTime;

    public BeijingBirthTime(ZonedDateTime dateTime) {
        this.dateTime = Objects.requireNonNull(dateTime, "Date-time is required");
    }

    public ZonedDateTime getDateTime() { return dateTime; }
    public LocalDate getDate() { return dateTime.toLocalDate(); }
    public LocalTime getTime() { return dateTime.toLocalTime(); }
}
