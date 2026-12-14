package org.acme;

import jakarta.enterprise.context.ApplicationScoped;
import org.acme.exception.custom.ResourceNotFoundException;

import java.time.LocalDateTime;
import java.util.List;

@ApplicationScoped
public class ActivityService {

    private static final List<Long> SCHEDULED_ACTIVITY_IDS = List.of(1L, 2L);

    public List<Long> getScheduledActivityIds() {
        return SCHEDULED_ACTIVITY_IDS;
    }

    public Long getActivitySpaceId(Long activityId) {
        if (activityId == 1L) {
            return 1L;
        }
        if (activityId == 2L) {
            return null;
        }
        throw new ResourceNotFoundException("Activity not found");
    }


    public LocalDateTime getActivityStartAt(Long activityId) {
        if (activityId == 1L) {
            return LocalDateTime.parse("2027-01-15T10:00:00");
        }
        if (activityId == 2L) {
            return LocalDateTime.parse("2027-01-15T14:00:00");
        }
        throw new ResourceNotFoundException("Activity not found");
    }

    public LocalDateTime getActivityEndAt(Long activityId) {
        if (activityId == 1L) {
            return getActivityStartAt(activityId).plusHours(2);
        }
        return getActivityStartAt(activityId).plusHours(1);
    }

    public int getActivityCapacity(Long activityId) {
        if (activityId == 1L) {
            return 20;
        }
        if (activityId == 2L) {
            return 30;
        }
        throw new ResourceNotFoundException("Activity not found");
    }
}
