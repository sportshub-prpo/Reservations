package si.sporthub.reservation.services;

import jakarta.enterprise.context.ApplicationScoped;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@ApplicationScoped
public class SpaceService {

    private static final UUID HALF_HOUR_SPACE_ID = UUID.fromString("00000003-0000-8000-8000-000000000002");
    private static final UUID NINETY_MINUTE_SPACE_ID = UUID.fromString("00000003-0000-8000-8000-000000000003");

    public LocalTime getOpeningTime(UUID spaceId, LocalDate date) {
        if (date.getDayOfWeek() == DayOfWeek.SATURDAY ||
                date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return LocalTime.of(9, 0);
        }
        return LocalTime.of(8, 0);
    }

    public LocalTime getClosingTime(UUID spaceId, LocalDate date) {
        if (date.getDayOfWeek() == DayOfWeek.SATURDAY ||
                date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return LocalTime.of(20, 0);
        }
        return LocalTime.of(22, 0);
    }

    public int getSlotDurationMinutes(UUID spaceId) {
        if (HALF_HOUR_SPACE_ID.equals(spaceId)) {
            return 30;
        }
        if (NINETY_MINUTE_SPACE_ID.equals(spaceId)) {
            return 90;
        }
        return 60;
    }

}
