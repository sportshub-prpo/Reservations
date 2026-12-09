package org.acme.model;
import java.time.OffsetDateTime;
public class Reservation {
    private Long id;
    private Long userId;
    private Long courtId;
    private Long activityId;
    private ReservationType type;
    private ReservationStatus status;
    private OffsetDateTime startAt;
    private OffsetDateTime endAt;
    private OffsetDateTime createdAt;


    public ReservationType getType() {
        return type;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public Long getCourtId() {
        return courtId;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public void setCourtId(Long courtId) {
        this.courtId = courtId;
    }

    public void setActivityId(Long activityId) {
        this.activityId = activityId;
    }

    public void setType(ReservationType type) {
        this.type = type;
    }

    public void setStatus(ReservationStatus status) {
        this.status = status;
    }

    public void setStartAt(OffsetDateTime startAt) {
        this.startAt = startAt;
    }

    public void setEndAt(OffsetDateTime endAt) {
        this.endAt = endAt;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public OffsetDateTime getEndAt() {
        return endAt;
    }

    public OffsetDateTime getStartAt() {
        return startAt;
    }

    public Long getActivityId() {
        return activityId;
    }

    public Long getUserId() {
        return userId;
    }
}