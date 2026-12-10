package org.acme;

import jakarta.enterprise.context.ApplicationScoped;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

@ApplicationScoped
public class SpaceService {

    public LocalTime getOpeningTime(Long spaceId, LocalDate date) {
        if (date.getDayOfWeek() == DayOfWeek.SATURDAY ||
                date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return LocalTime.of(9, 0);
        }
        return LocalTime.of(8, 0);
    }

    public LocalTime getClosingTime(Long spaceId, LocalDate date) {
        if (date.getDayOfWeek() == DayOfWeek.SATURDAY ||
                date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return LocalTime.of(20, 0);
        }
        return LocalTime.of(22, 0);
    }

    public int getSlotDurationMinutes(Long spaceId) {
        if (spaceId == 2L) {
            return 30;
        }
        if (spaceId == 3L) {
            return 90;
        }
        return 60;
    }

}
