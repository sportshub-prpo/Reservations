package org.acme;
import jakarta.enterprise.context.ApplicationScoped;
import org.acme.model.Reservation;
import org.acme.model.ReservationType;
import org.acme.model.ReservationStatus;
import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.acme.exception.custom.*;

@ApplicationScoped
public class ReservationService {
    private final Map<Long, Reservation> reservations = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    // NEW: Mock scheduled activities
    private static final List<Long> SCHEDULED_ACTIVITY_IDS = List.of(1L, 2L);

    private boolean isSpaceAvailable(Long spaceId, LocalDateTime startAt, LocalDateTime endAt, Long excludedId) {
        for (Reservation reservation : reservations.values()) {

            if (reservation.getId().equals(excludedId)) {
                continue;
            }

            if (reservation.getType() == ReservationType.SPACE &&
                    reservation.getStatus() == ReservationStatus.CONFIRMED &&
                    spaceId.equals(reservation.getSpaceId())) {

                if (startAt.isBefore(reservation.getEndAt()) &&
                        endAt.isAfter(reservation.getStartAt())) {
                    return false;
                }
            }
        }
        // NEW: Check conflicts with scheduled activities
        for (Long activityId : SCHEDULED_ACTIVITY_IDS) {
            if (spaceId.equals(getActivitySpaceId(activityId))) {
                if (startAt.isBefore(getActivityEndAt(activityId)) &&
                        endAt.isAfter(getActivityStartAt(activityId))) {
                    return false;
                }
            }
        }
        return true;
    }

    private void validateTimeSlot(LocalDateTime startAt, LocalDateTime endAt) {
        if (startAt == null || endAt == null) {
            throw new ResourceNotFoundException("Start and end times are required");
        }
        if (!startAt.isBefore(endAt)) {
            throw new ResourceNotFoundException("End time must be after start time");
        }
        if (startAt.isBefore(LocalDateTime.now())) {
            throw new ResourceNotFoundException("Cannot reserve a time slot in the past");
        }
    }

    private void validateSpaceTimeSlot(Long spaceId, LocalDateTime startAt, LocalDateTime endAt) {
        validateTimeSlot(startAt, endAt);
        LocalDate date = startAt.toLocalDate();
        if (!date.equals(endAt.toLocalDate())) {
            throw new ResourceNotFoundException("Reservation must start and end on the same day");
        }
        LocalTime openingTime = getOpeningTime(spaceId, date);
        LocalTime closingTime = getClosingTime(spaceId, date);
        LocalTime startTime = startAt.toLocalTime();
        LocalTime endTime = endAt.toLocalTime();
        if (startTime.isBefore(openingTime) || endTime.isAfter(closingTime)) {
            throw new ResourceNotFoundException("Reservation is outside opening hours");
        }
        // CHANGED: Also check nanoseconds
        if (startTime.getSecond() != 0 || endTime.getSecond() != 0 ||
                startTime.getNano() != 0 || endTime.getNano() != 0) {
            throw new ResourceNotFoundException("Reservation must use whole minutes");
        }
        int slotDuration = getSlotDurationMinutes(spaceId);
        long minutesFromOpening = Duration.between(openingTime, startTime).toMinutes();
        long reservationDuration = Duration.between(startAt, endAt).toMinutes();
        if (minutesFromOpening % slotDuration != 0) {
            throw new ResourceNotFoundException("Invalid reservation start time");
        }
        if (reservationDuration % slotDuration != 0) {
            throw new ResourceNotFoundException("Invalid reservation duration");
        }
    }

    public synchronized Reservation createSpaceReservation(Long userId, Long spaceId, LocalDateTime startAt, LocalDateTime endAt) {
        if (userId == null || userId <= 0 || spaceId == null || spaceId <= 0) {
            throw new ResourceNotFoundException("Invalid user or space ID");
        }
        // CHANGED: Validate opening hours and slot duration
        validateSpaceTimeSlot(spaceId, startAt, endAt);
        if (!isSpaceAvailable(spaceId, startAt, endAt, null)) {
            throw new ReservationConflictException("Space is not available");
        }
        Reservation reservation = new Reservation();
        reservation.setId(nextId.getAndIncrement());
        reservation.setUserId(userId);
        reservation.setSpaceId(spaceId);
        reservation.setType(ReservationType.SPACE);
        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservation.setStartAt(startAt);
        reservation.setEndAt(endAt);
        reservation.setCreatedAt(LocalDateTime.now());
        reservations.put(reservation.getId(), reservation);
        return reservation;
    }

    public synchronized Reservation getReservation(Long id,Long userId) {
        if (id == null || id <= 0) {
            throw new ResourceNotFoundException("Invalid reservation ID");
        }

        if (userId == null || userId <= 0) {
            throw new ResourceNotFoundException("Invalid user ID");
        }

        Reservation reservation = reservations.get(id);

        if (reservation == null) {
            throw new ResourceNotFoundException("Reservation not found");
        }

        if (!userId.equals(reservation.getUserId())) {
            throw new ResourceNotFoundException("Reservation not found");
        }

        updateReservationStatuses();

        return reservation;
    }

    public synchronized List<Reservation> getMyReservations(Long userId, ReservationType type, ReservationStatus status, Integer limit, Integer offset) {
        if (userId == null || userId <= 0) {
            throw new ResourceNotFoundException("Invalid user ID");
        }
        int maxResults = limit == null ? 20 : limit;
        int skipResults = offset == null ? 0 : offset;
        if (maxResults < 1 || maxResults > 100 || skipResults < 0) {
            throw new ResourceNotFoundException("Invalid pagination parameters");
        }
        updateReservationStatuses();
        return reservations.values().stream()
                .filter(r -> userId.equals(r.getUserId()))
                .filter(r -> type == null || r.getType() == type)
                .filter(r -> status == null || r.getStatus() == status)
                .sorted(Comparator.comparing(Reservation::getId))
                .skip(skipResults)
                .limit(maxResults)
                .toList();
    }

    public synchronized void cancelReservation(Long id,Long userId) {
        Reservation reservation = getReservation(id,userId);
        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            return;
        }
        if (reservation.getStatus() == ReservationStatus.COMPLETED) {
            throw new ReservationConflictException("Completed reservations cannot be cancelled");
        }
        if (!reservation.getStartAt().isAfter(LocalDateTime.now())){
            throw new ReservationConflictException("Reservations that have already started cannot be cancelled");
        }
        reservation.setStatus(ReservationStatus.CANCELLED);
    }

    public synchronized Reservation updateReservation(Long id, LocalDateTime startAt, LocalDateTime endAt,Long userId) {
        Reservation reservation = getReservation(id,userId);
        if (reservation.getType() != ReservationType.SPACE) {
            throw new ReservationConflictException("Activity reservations cannot be rescheduled");
        }
        if (reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new ReservationConflictException("Only confirmed reservations can be updated");
        }
        if(!reservation.getStartAt().isAfter(LocalDateTime.now())){
            throw new ReservationConflictException("Reservations that have already started cannot be updated");
        }
        // CHANGED: Validate opening hours and slot duration
        validateSpaceTimeSlot(reservation.getSpaceId(), startAt, endAt);
        if (!isSpaceAvailable(reservation.getSpaceId(), startAt, endAt, id)) {
            throw new ReservationConflictException("Space is not available");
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

    // CHANGED: Only userId and activityId are required
    public synchronized Reservation createActivityReservation(Long userId, Long activityId) {
        if (userId == null || userId <= 0 || activityId == null || activityId <= 0) {
            throw new ResourceNotFoundException("Invalid reservation data");
        }
        // NEW: Get activity information from mock methods
        int capacity = getActivityCapacity(activityId);
        LocalDateTime startAt = getActivityStartAt(activityId);
        LocalDateTime endAt = getActivityEndAt(activityId);
        // NEW: Prevent registration after activity has started
        if (!startAt.isAfter(LocalDateTime.now())) {
            throw new ReservationConflictException("Activity has already started");
        }
        validateTimeSlot(startAt, endAt);
        if (hasActivityReservation(userId, activityId)) {
            throw new ReservationConflictException("User already has a reservation for this activity");
        }
        if (countActivityReservations(activityId) >= capacity) {
            throw new ReservationConflictException("Activity is full");
        }
        Reservation reservation = new Reservation();
        reservation.setId(nextId.getAndIncrement());
        reservation.setUserId(userId);
        reservation.setActivityId(activityId);
        reservation.setType(ReservationType.ACTIVITY);
        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservation.setStartAt(startAt);
        reservation.setEndAt(endAt);
        reservation.setCreatedAt(LocalDateTime.now());
        reservations.put(reservation.getId(), reservation);
        return reservation;
    }

    // CHANGED: Dynamic opening hours and slot duration
    public synchronized Map<String, Object> getSpaceAvailability(Long spaceId, LocalDate date) {
        if (spaceId == null || spaceId <= 0 || date == null) {
            throw new ResourceNotFoundException("Invalid space ID or date");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new ResourceNotFoundException("Date cannot be in the past");
        }
        LocalTime openingTime = getOpeningTime(spaceId, date);
        LocalTime closingTime = getClosingTime(spaceId, date);
        int slotDuration = getSlotDurationMinutes(spaceId);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startAt = date.atTime(openingTime);
        LocalDateTime closingAt = date.atTime(closingTime);
        List<Map<String, LocalDateTime>> availableSlots = new ArrayList<>();
        while (!startAt.plusMinutes(slotDuration).isAfter(closingAt)) {
            LocalDateTime endAt = startAt.plusMinutes(slotDuration);
            if (!startAt.isBefore(now) &&
                    isSpaceAvailable(spaceId, startAt, endAt, null)) {
                availableSlots.add(Map.of(
                        "startAt", startAt,
                        "endAt", endAt
                ));
            }
            startAt = endAt;
        }
        return Map.of(
                "spaceId", spaceId,
                "facilityId", 1L,
                "date", date,
                "availableSlots", availableSlots
        );
    }

    // CHANGED: Capacity is no longer a parameter
    public synchronized Map<String, Object> getActivityAvailability(Long activityId) {
        if (activityId == null || activityId <= 0) {
            throw new ResourceNotFoundException("Invalid activity ID");
        }
        // NEW: Get activity information
        int capacity = getActivityCapacity(activityId);
        LocalDateTime startAt = getActivityStartAt(activityId);
        long reservedSpots = countActivityReservations(activityId);
        long availableSpots = Math.max(0, capacity - reservedSpots);
        return Map.of(
                "activityId", activityId,
                "capacity", capacity,
                "reservedSpots", reservedSpots,
                "availableSpots", availableSpots,
                // CHANGED: Activity must not have started
                "available", availableSpots > 0 && startAt.isAfter(LocalDateTime.now())
        );
    }

    private void updateReservationStatuses() {
        LocalDateTime now = LocalDateTime.now();
        for (Reservation reservation : reservations.values()) {
            if (reservation.getStatus() == ReservationStatus.CONFIRMED &&
                    !reservation.getEndAt().isAfter(now)) {
                reservation.setStatus(ReservationStatus.COMPLETED);
            }
        }
    }

    // MOCK FACILITY SERVICE METHODS

    private LocalTime getOpeningTime(Long spaceId, LocalDate date) {
        if (date.getDayOfWeek() == DayOfWeek.SATURDAY ||
                date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return LocalTime.of(9, 0);
        }
        return LocalTime.of(8, 0);
    }

    private LocalTime getClosingTime(Long spaceId, LocalDate date) {
        if (date.getDayOfWeek() == DayOfWeek.SATURDAY ||
                date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return LocalTime.of(20, 0);
        }
        return LocalTime.of(22, 0);
    }

    private int getSlotDurationMinutes(Long spaceId) {
        if (spaceId == 2L) {
            return 30;
        }
        if (spaceId == 3L) {
            return 90;
        }
        return 60;
    }

    // MOCK ACTIVITY SERVICE METHODS

    // NEW: Get the space associated with an activity
    private Long getActivitySpaceId(Long activityId) {
        if (activityId == 1L) {
            return 1L;
        }
        if (activityId == 2L) {
            return null;
        }
        throw new ResourceNotFoundException("Activity not found");
    }

    // NEW: Get activity start time
    private LocalDateTime getActivityStartAt(Long activityId) {
        if (activityId == 1L) {
            return LocalDateTime.parse("2027-01-15T10:00:00");
        }
        if (activityId == 2L) {
            return LocalDateTime.parse("2027-01-15T14:00:00");
        }
        throw new ResourceNotFoundException("Activity not found");
    }

    // NEW: Get activity end time
    private LocalDateTime getActivityEndAt(Long activityId) {
        if (activityId == 1L) {
            return getActivityStartAt(activityId).plusHours(2);
        }
        return getActivityStartAt(activityId).plusHours(1);
    }

    // NEW: Get activity capacity
    private int getActivityCapacity(Long activityId) {
        if (activityId == 1L) {
            return 20;
        }
        if (activityId == 2L) {
            return 30;
        }
        throw new ResourceNotFoundException("Activity not found");
    }
}