package com.ee5805.oracle.web;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public final class TimeZoneOptions {
    private static final List<String> COMMON = List.of(
            "Asia/Shanghai", "Asia/Hong_Kong", "Asia/Tokyo", "Asia/Singapore",
            "Asia/Seoul", "Asia/Bangkok", "Asia/Kolkata", "Asia/Dubai",
            "Europe/London", "Europe/Paris", "America/New_York", "America/Chicago",
            "America/Denver", "America/Los_Angeles", "Australia/Sydney",
            "Pacific/Auckland", "UTC");
    private static final List<String> ALL = createOptions();
    private static final List<String> REMAINING = createRemaining();

    private TimeZoneOptions() { }
    public static List<String> common() { return COMMON; }
    public static List<String> all() { return ALL; }
    public static List<String> remaining() { return REMAINING; }

    private static List<String> createOptions() {
        Set<String> ordered = new LinkedHashSet<>(COMMON);
        ordered.addAll(new TreeSet<>(ZoneId.getAvailableZoneIds()));
        return Collections.unmodifiableList(new ArrayList<>(ordered));
    }

    private static List<String> createRemaining() {
        TreeSet<String> zones = new TreeSet<>(ZoneId.getAvailableZoneIds());
        zones.removeAll(COMMON);
        return Collections.unmodifiableList(new ArrayList<>(zones));
    }
}
