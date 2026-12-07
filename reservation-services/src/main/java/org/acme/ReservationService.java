package org.acme;
import jakarta.enterprise.context.ApplicationScoped;
import org.acme.model.Reservation;
import org.acme.model.ReservationType;
import org.acme.model.ReservationStatus;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@ApplicationScoped
public class ReservationService {
    private final Map<Long, Reservation> reservations = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);


    private boolean isCourtAvailable(Long courtId, OffsetDateTime startAt, OffsetDateTime endAt, Long excludedId) {

        for (Reservation reservation : reservations.values()) {

            if (reservation.getId().equals(excludedId)) {
                continue;
            }

            if(reservation.getType() == ReservationType.COURT &&
               reservation.getStatus() == ReservationStatus.CONFIRMED &&
               courtId.equals(reservation.getCourtId())){
                return false;
            }
        }

        return true;
    }

    private void validateTimeSlot(OffsetDateTime startAt, OffsetDateTime endAt) {
        if (startAt == null || endAt == null) {
            throw new IllegalArgumentException("Start and end times are required");
        }
        if (!startAt.isBefore(endAt)) {
            throw new IllegalArgumentException("End time must be after start time");
        }
        if (startAt.isBefore(OffsetDateTime.now())) {
            throw new IllegalArgumentException("Cannot reserve a time slot in the past");
        }
    }

    public synchronized Reservation createCourtReservation(Long userId, Long courtId, OffsetDateTime startAt, OffsetDateTime endAt) {
        if (userId == null || userId <= 0 || courtId == null || courtId <= 0) {
            throw new IllegalArgumentException("Invalid user or court ID");
        }
        validateTimeSlot(startAt, endAt);
        if (!isCourtAvailable(courtId, startAt, endAt, null)) {
            throw new IllegalStateException("Court is not available");
        }
        Reservation reservation = new Reservation();
        reservation.setId(nextId.getAndIncrement());
        reservation.setUserId(userId);
        reservation.setCourtId(courtId);
        reservation.setType(ReservationType.COURT);
        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservation.setStartAt(startAt);
        reservation.setEndAt(endAt);
        reservation.setCreatedAt(OffsetDateTime.now());
        reservations.put(reservation.getId(), reservation);
        return reservation;
    }

    public Reservation getReservation(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Invalid reservation ID");
        }
        Reservation reservation = reservations.get(id);
        if (reservation == null) {
            throw new NoSuchElementException("Reservation not found");
        }
        return reservation;
    }

    public List<Reservation> getMyReservations(Long userId, ReservationType type, ReservationStatus status, Integer limit, Integer offset) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("Invalid user ID");
        }
        int maxResults = limit == null ? 20 : limit;
        int skipResults = offset == null ? 0 : offset;
        if (maxResults < 1 || maxResults > 100 || skipResults < 0) {
            throw new IllegalArgumentException("Invalid pagination parameters");
        }
        return reservations.values().stream()
                .filter(r -> userId.equals(r.getUserId()))
                .filter(r -> type == null || r.getType() == type)
                .filter(r -> status == null || r.getStatus() == status)
                .sorted(Comparator.comparing(Reservation::getId))
                .skip(skipResults)
                .limit(maxResults)
                .toList();
    }

    public synchronized void cancelReservation(Long id) {
        Reservation reservation = getReservation(id);
        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            return;
        }
        if (reservation.getStatus() == ReservationStatus.COMPLETED) {
            throw new IllegalStateException("Completed reservations cannot be cancelled");
        }
        reservation.setStatus(ReservationStatus.CANCELLED);
    }

    public synchronized Reservation updateReservation(Long id, OffsetDateTime startAt, OffsetDateTime endAt) {
        Reservation reservation = getReservation(id);

        if (reservation.getType() != ReservationType.COURT) {
            throw new IllegalStateException("Activity reservations cannot be rescheduled");
        }

        if (reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new IllegalStateException("Only confirmed reservations can be updated");
        }

        validateTimeSlot(startAt, endAt);

        if (!isCourtAvailable(reservation.getCourtId(), startAt, endAt, id)) {
            throw new IllegalStateException("Court is not available");
        }

        reservation.setStartAt(startAt);
        reservation.setEndAt(endAt);

        return reservation;

    }


    private long countActivityReservations(Long activityId) {
        return reservations.values().stream()
                .filter(r -> r.getType() == ReservationType.ACTIVITY)
                .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED)
                .filter(r -> activityId.equals(r.getActivityId()))
                .count();
    }

    private boolean hasActivityReservation(Long userId, Long activityId) {
        return reservations.values().stream()
                .anyMatch(r -> r.getType() == ReservationType.ACTIVITY &&
                        r.getStatus() == ReservationStatus.CONFIRMED &&
                        userId.equals(r.getUserId()) &&
                        activityId.equals(r.getActivityId()));
    }

    public synchronized Reservation createActivityReservation(Long userId, Long activityId, int capacity, OffsetDateTime startAt, OffsetDateTime endAt) {
        if (userId == null || userId <= 0 || activityId == null || activityId <= 0 || capacity <= 0) {
            throw new IllegalArgumentException("Invalid reservation data");
        }
        validateTimeSlot(startAt, endAt);
        if (hasActivityReservation(userId, activityId)) {
            throw new IllegalStateException("User already has a reservation for this activity");
        }
        if (countActivityReservations(activityId) >= capacity) {
            throw new IllegalStateException("Activity is full");
        }
        Reservation reservation = new Reservation();
        reservation.setId(nextId.getAndIncrement());
        reservation.setUserId(userId);
        reservation.setActivityId(activityId);
        reservation.setType(ReservationType.ACTIVITY);
        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservation.setStartAt(startAt);
        reservation.setEndAt(endAt);
        reservation.setCreatedAt(OffsetDateTime.now());
        reservations.put(reservation.getId(), reservation);
        return reservation;
    }
}