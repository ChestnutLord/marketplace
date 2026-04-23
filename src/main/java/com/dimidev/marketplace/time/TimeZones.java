package com.dimidev.marketplace.time;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

public final class TimeZones {

    public static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");

    private TimeZones() {}

    public static LocalDateTime nowMoscowLocal() {
        return LocalDateTime.now(MOSCOW);
    }

    public static ZonedDateTime nowMoscowZoned() {
        return ZonedDateTime.now(MOSCOW);
    }

    public static ZonedDateTime toMoscowZoned(LocalDateTime local) {
        if (local == null) {
            return null;
        }
        return local.atZone(MOSCOW);
    }
}
