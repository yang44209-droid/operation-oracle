package com.ee5805.oracle.time;

import com.ee5805.oracle.model.BeijingBirthTime;
import com.ee5805.oracle.model.BirthProfile;
import java.time.ZoneId;
import java.time.ZonedDateTime;

public final class BeijingTimeConverter {
    public static final ZoneId BEIJING_ZONE = ZoneId.of("Asia/Shanghai");

    public BeijingBirthTime convert(BirthProfile profile) {
        if (profile == null) throw new IllegalArgumentException("Birth profile is required");
        ZonedDateTime source = ZonedDateTime.of(profile.getBirthDate(), profile.getBirthTime(), profile.getBirthZone());
        return new BeijingBirthTime(source.withZoneSameInstant(BEIJING_ZONE));
    }
}
