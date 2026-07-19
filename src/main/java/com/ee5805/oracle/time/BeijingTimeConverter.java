package com.ee5805.oracle.time;

import com.ee5805.oracle.model.BeijingBirthTime;
import com.ee5805.oracle.model.BirthProfile;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.List;

public final class BeijingTimeConverter {
    public static final ZoneId BEIJING_ZONE = ZoneId.of("Asia/Shanghai");

    public BeijingBirthTime convert(BirthProfile profile) {
        if (profile == null) throw new IllegalArgumentException("Birth profile is required");
        LocalDateTime localBirthTime = LocalDateTime.of(profile.getBirthDate(), profile.getBirthTime());
        List<ZoneOffset> validOffsets = profile.getBirthZone().getRules().getValidOffsets(localBirthTime);
        if (validOffsets.isEmpty()) {
            throw new DateTimeException("Birth time falls in a daylight-saving gap");
        }
        if (validOffsets.size() > 1) {
            throw new DateTimeException("Birth time is ambiguous during a daylight-saving overlap");
        }
        ZonedDateTime source = ZonedDateTime.ofStrict(localBirthTime, validOffsets.get(0), profile.getBirthZone());
        return new BeijingBirthTime(source.withZoneSameInstant(BEIJING_ZONE));
    }
}
