package org.acme;
import org.acme.model.Reservation;

import jakarta.inject.Inject;
import jakarta.enterprise.context.ApplicationScoped;
import org.acme.model.ReservationType;
import org.acme.model.ReservationStatus;
import java.time.*;
import java.util.*;

import org.acme.exception.custom.*;
import org.acme.persistence.ReservationDao;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class ReservationService {


    @Inject
    ReservationDao persistence;

    @Inject
    SpaceService spaceService;

    @Inject
    ActivityService activityService;

    private boolean isSpaceAvailable(Long spaceId, LocalDateTime startAt, LocalDateTime endAt, Long excludedId) {
        for (Reservation reservation : persistence.findBySpaceId(spaceId)) {

            if (reservation.getId().equals(excludedId)) {
                continue;
            }

            if (reservation.getType() == ReservationType.SPACE &&
                    reservation.getStatus() == ReservationStatus.CONFIRMED) {

                if (startAt.isBefore(reservation.getEndAt()) &&
                        endAt.isAfter(reservation.getStartAt())) {
                    return false;
                }
            }
        }

        for (Long activityId : activityService.getScheduledActivityIds()) {
            if (spaceId.equals(activityService.getActivitySpaceId(activityId))) {
                if (startAt.isBefore(activityService.getActivityEndAt(activityId)) &&
                        endAt.isAfter(activityService.getActivityStartAt(activityId))) {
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
            throw new InvalidReservationException("End time must be after start time");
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
        LocalTime openingTime = spaceService.getOpeningTime(spaceId, date);
        LocalTime closingTime = spaceService.getClosingTime(spaceId, date);
        LocalTime startTime = startAt.toLocalTime();
        LocalTime endTime = endAt.toLocalTime();
        if (startTime.isBefore(openingTime) || endTime.isAfter(closingTime)) {
            throw new InvalidReservationException("Reservation is outside opening hours");
        }

        if (startTime.getSecond() != 0 || endTime.getSecond() != 0) {
            throw new ResourceNotFoundException("Reservation must use whole minutes");
        }
        int slotDuration = spaceService.getSlotDurationMinutes(spaceId);
        long minutesFromOpening = Duration.between(openingTime, startTime).toMinutes();
        long reservationDuration = Duration.between(startAt, endAt).toMinutes();
        if (minutesFromOpening % slotDuration != 0) {
            throw new ResourceNotFoundException("Invalid reservation start time");
        }
        if (reservationDuration % slotDuration != 0) {
            throw new ResourceNotFoundException("Invalid reservation duration");
        }
    }


    @Transactional
    public synchronized Reservation createSpaceReservation(Long userId, Long spaceId, LocalDateTime startAt, LocalDateTime endAt) {
        if (userId == null || userId <= 0 || spaceId == null || spaceId <= 0) {
            throw new ResourceNotFoundException("Invalid user or space ID");
        }

        validateSpaceTimeSlot(spaceId, startAt, endAt);
        if (!isSpaceAvailable(spaceId, startAt, endAt, null)) {
            throw new ReservationConflictException("Space is not available");
        }
        Reservation reservation = new Reservation();
        reservation.setUserId(userId);
        reservation.setSpaceId(spaceId);
        reservation.setType(ReservationType.SPACE);
        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservation.setStartAt(startAt);
        reservation.setEndAt(endAt);
        reservation.setCreatedAt(LocalDateTime.now());
        return persistence.save(reservation);
    }

    @Transactional
    public synchronized Reservation getReservation(Long id,Long userId) {
        if (id == null || id <= 0) {
            throw new ResourceNotFoundException("Invalid reservation ID");
        }

        if (userId == null || userId <= 0) {
            throw new ResourceNotFoundException("Invalid user ID");
        }

        Reservation reservation = persistence.findById(id).orElseThrow(() -> new ResourceNotFoundException("Reservation not found"));

        if (!userId.equals(reservation.getUserId())) {
            throw new ResourceNotFoundException("Reservation not found");
        }

        if (reservation.getStatus() == ReservationStatus.CONFIRMED &&
                !reservation.getEndAt().isAfter(LocalDateTime.now())) {
            reservation.setStatus(ReservationStatus.COMPLETED);
            if (!persistence.update(reservation)) {
                throw new ResourceNotFoundException("Reservation not found");
            }
        }

        return reservation;
    }

    @Transactional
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
        return persistence.findByUserId(userId).stream()
                .filter(r -> type == null || r.getType() == type)
                .filter(r -> status == null || r.getStatus() == status)
                .sorted(Comparator.comparing(Reservation::getId))
                .skip(skipResults)
                .limit(maxResults)
                .toList();
    }

    @Transactional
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

        if (!persistence.update(reservation)) {
            throw new ResourceNotFoundException("Reservation not found");
        }
    }

    @Transactional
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

        validateSpaceTimeSlot(reservation.getSpaceId(), startAt, endAt);
        if (!isSpaceAvailable(reservation.getSpaceId(), startAt, endAt, id)) {
            throw new ReservationConflictException("Space is not available");
        }
        reservation.setStartAt(startAt);
        reservation.setEndAt(endAt);

        if (!persistence.update(reservation)) {
            throw new ResourceNotFoundException("Reservation not found");
        }

        return reservation;
    }

    private long countActivityReservations(Long activityId) {
        return persistence.findByActivityId(activityId).stream()
                .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED)
                .count();
    }

    private boolean hasActivityReservation(Long userId, Long activityId) {
        return persistence.findByActivityId(activityId).stream()
                .anyMatch(r -> r.getType() == ReservationType.ACTIVITY &&
                        r.getStatus() == ReservationStatus.CONFIRMED &&
                        userId.equals(r.getUserId()));
    }

    @Transactional
    public synchronized Reservation createActivityReservation(Long userId, Long activityId) {
        if (userId == null || userId <= 0 || activityId == null || activityId <= 0) {
            throw new ResourceNotFoundException("Invalid reservation data");
        }

        int capacity = activityService.getActivityCapacity(activityId);
        LocalDateTime startAt = activityService.getActivityStartAt(activityId);
        LocalDateTime endAt = activityService.getActivityEndAt(activityId);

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
        reservation.setUserId(userId);
        reservation.setActivityId(activityId);
        reservation.setType(ReservationType.ACTIVITY);
        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservation.setStartAt(startAt);
        reservation.setEndAt(endAt);
        reservation.setCreatedAt(LocalDateTime.now());
        return persistence.save(reservation);
    }

    public synchronized Map<String, Object> getSpaceAvailability(Long spaceId, LocalDate date) {
        if (spaceId == null || spaceId <= 0 || date == null) {
            throw new ResourceNotFoundException("Invalid space ID or date");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new InvalidReservationException("Date cannot be in the past");
        }
        LocalTime openingTime = spaceService.getOpeningTime(spaceId, date);
        LocalTime closingTime = spaceService.getClosingTime(spaceId, date);

        int slotDuration = spaceService.getSlotDurationMinutes(spaceId);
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


    public synchronized Map<String, Object> getActivityAvailability(Long activityId) {
        if (activityId == null || activityId <= 0) {
            throw new ResourceNotFoundException("Invalid activity ID");
        }

        int capacity = activityService.getActivityCapacity(activityId);
        LocalDateTime startAt = activityService.getActivityStartAt(activityId);
        long reservedSpots = countActivityReservations(activityId);
        long availableSpots = Math.max(0, capacity - reservedSpots);
        return Map.of(
                "activityId", activityId,
                "capacity", capacity,
                "reservedSpots", reservedSpots,
                "availableSpots", availableSpots,
                "available", availableSpots > 0 && startAt.isAfter(LocalDateTime.now())
        );
    }

    private void updateReservationStatuses() {
        LocalDateTime now = LocalDateTime.now();
        for (Reservation reservation : persistence.findAll()) {
            if (reservation.getStatus() == ReservationStatus.CONFIRMED &&
                    !reservation.getEndAt().isAfter(now)) {
                reservation.setStatus(ReservationStatus.COMPLETED);
                if (!persistence.update(reservation)) {
                    throw new ResourceNotFoundException("Reservation not found");
                }
            }
        }
    }


}