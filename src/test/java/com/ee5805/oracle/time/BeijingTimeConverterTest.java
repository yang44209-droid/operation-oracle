package com.ee5805.oracle.time;

import com.ee5805.oracle.model.BeijingBirthTime;
import com.ee5805.oracle.model.BirthProfile;
import org.junit.jupiter.api.Test;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

class BeijingTimeConverterTest {
    private final BeijingTimeConverter converter = new BeijingTimeConverter();

    @Test void shanghaiAndHongKongKeepLocalTime() {
        LocalDate date = LocalDate.of(2000, 1, 2);
        LocalTime time = LocalTime.of(3, 4, 5, 600);
        assertEquals(time, converter.convert(new BirthProfile(date, time, "Asia/Shanghai")).getTime());
        assertEquals(time, converter.convert(new BirthProfile(date, time, "Asia/Hong_Kong")).getTime());
    }
    @Test void convertsTokyo() {
        assertTime("Asia/Tokyo", LocalDate.of(2000, 1, 2), LocalTime.of(9, 30), LocalDate.of(2000, 1, 2), LocalTime.of(8, 30));
    }
    @Test void convertsLondonWinterAndSummerUsingDstRules() {
        assertTime("Europe/London", LocalDate.of(2024, 1, 15), LocalTime.NOON, LocalDate.of(2024, 1, 15), LocalTime.of(20, 0));
        assertTime("Europe/London", LocalDate.of(2024, 7, 15), LocalTime.NOON, LocalDate.of(2024, 7, 15), LocalTime.of(19, 0));
    }
    @Test void convertsNewYorkSummerUsingDstRules() {
        assertTime("America/New_York", LocalDate.of(2024, 7, 15), LocalTime.NOON, LocalDate.of(2024, 7, 16), LocalTime.MIDNIGHT);
    }
    @Test void rejectsInvalidZoneAtConstruction() {
        assertThrows(DateTimeException.class, () -> new BirthProfile(LocalDate.now(), LocalTime.NOON, "Mars/Olympus"));
    }
    @Test void rejectsLondonDstGap() {
        BirthProfile profile = new BirthProfile(LocalDate.of(2024, 3, 31), LocalTime.of(1, 30), "Europe/London");
        assertThrows(DateTimeException.class, () -> converter.convert(profile));
    }
    @Test void rejectsLondonDstOverlap() {
        BirthProfile profile = new BirthProfile(LocalDate.of(2024, 10, 27), LocalTime.of(1, 30), "Europe/London");
        assertThrows(DateTimeException.class, () -> converter.convert(profile));
    }
    private void assertTime(String zone, LocalDate date, LocalTime time, LocalDate expectedDate, LocalTime expectedTime) {
        BeijingBirthTime result = converter.convert(new BirthProfile(date, time, zone));
        assertEquals(expectedDate, result.getDate()); assertEquals(expectedTime, result.getTime());
        assertEquals(BeijingTimeConverter.BEIJING_ZONE, result.getDateTime().getZone());
    }
}
