package com.dimidev.marketplace.mapper;

import com.dimidev.marketplace.time.TimeZones;
import org.mapstruct.Named;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;

@Component
public class DateTimeMapper {

    @Named("moscowZoned")
    public ZonedDateTime localDateTimeToMoscowZoned(LocalDateTime local) {
        return TimeZones.toMoscowZoned(local);
    }
}
