package si.sporthub.reservation.api.client.dto;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SpaceResponse(
        UUID id,
        UUID facilityId,
        Integer slotDurationMinutes,
        Set<OpeningHoursResponse> openingHours
) {
    public record OpeningHoursResponse(
            DayOfWeek dayOfWeek,
            LocalTime openingTime,
            LocalTime closingTime
    ) {}
}