package si.sporthub.reservation.services.model;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;
import java.util.UUID;
public record SpaceDetails(
        UUID id,
        UUID facilityId,
        Integer slotDuration,
        Set<OpeningHours> openingHours
) {
    public record OpeningHours(
            DayOfWeek dayOfWeek,
            LocalTime openingTime,
            LocalTime closingTime
    ) {}
}