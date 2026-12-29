package si.sporthub.reservation.services;

import jakarta.enterprise.context.ApplicationScoped;
import si.sporthub.reservation.services.exception.custom.ResourceNotFoundException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class ActivityService {

    private static final UUID FIRST_ACTIVITY_ID = UUID.fromString("00000004-0000-8000-8000-000000000001");
    private static final UUID SECOND_ACTIVITY_ID = UUID.fromString("00000004-0000-8000-8000-000000000002");
    private static final UUID FIRST_ACTIVITY_SPACE_ID = UUID.fromString("00000003-0000-8000-8000-000000000001");
    private static final List<UUID> SCHEDULED_ACTIVITY_IDS = List.of(FIRST_ACTIVITY_ID, SECOND_ACTIVITY_ID);

    public List<UUID> getScheduledActivityIds() {
        return SCHEDULED_ACTIVITY_IDS;
    }

    public UUID getActivitySpaceId(UUID activityId) {
        if (FIRST_ACTIVITY_ID.equals(activityId)) {
            return FIRST_ACTIVITY_SPACE_ID;
        }
        if (SECOND_ACTIVITY_ID.equals(activityId)) {
            return null;
        }
        throw new ResourceNotFoundException("Activity not found");
    }


    public LocalDateTime getActivityStartAt(UUID activityId) {
        if (FIRST_ACTIVITY_ID.equals(activityId)) {
            return LocalDateTime.parse("2027-01-15T10:00:00");
        }
        if (SECOND_ACTIVITY_ID.equals(activityId)) {
            return LocalDateTime.parse("2027-01-15T14:00:00");
        }
        throw new ResourceNotFoundException("Activity not found");
    }

    public LocalDateTime getActivityEndAt(UUID activityId) {
        if (FIRST_ACTIVITY_ID.equals(activityId)) {
            return getActivityStartAt(activityId).plusHours(2);
        }
        return getActivityStartAt(activityId).plusHours(1);
    }

    public int getActivityCapacity(UUID activityId) {
        if (FIRST_ACTIVITY_ID.equals(activityId)) {
            return 20;
        }
        if (SECOND_ACTIVITY_ID.equals(activityId)) {
            return 30;
        }
        throw new ResourceNotFoundException("Activity not found");
    }
}
