package si.sporthub.reservation.persistence.model;
import java.time.LocalDateTime;
import java.util.UUID;
public class Reservation {
    private UUID id;
    private UUID userId;
    private UUID spaceId;
    private UUID activityId;
    private ReservationType type;
    private ReservationStatus status;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private LocalDateTime createdAt;


    public ReservationType getType() {
        return type;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public UUID getSpaceId() {
        return spaceId;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public void setSpaceId(UUID spaceId) {
        this.spaceId = spaceId;
    }

    public void setActivityId(UUID activityId) {
        this.activityId = activityId;
    }

    public void setType(ReservationType type) {
        this.type = type;
    }

    public void setStatus(ReservationStatus status) {
        this.status = status;
    }

    public void setStartAt(LocalDateTime startAt) {
        this.startAt = startAt;
    }

    public void setEndAt(LocalDateTime endAt) {
        this.endAt = endAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public UUID getId() {
        return id;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getEndAt() {
        return endAt;
    }

    public LocalDateTime getStartAt() {
        return startAt;
    }

    public UUID getActivityId() {
        return activityId;
    }

    public UUID getUserId() {
        return userId;
    }
}