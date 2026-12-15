package org.acme;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.acme.exception.custom.InvalidReservationException;
import org.acme.model.Reservation;
import org.acme.model.ReservationType;
import org.acme.model.ReservationStatus;
import org.acme.exception.custom.ResourceNotFoundException;
import org.acme.exception.custom.ReservationConflictException;
import org.acme.persistence.ReservationDao;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class ReservationServiceTest {

    @Mock
    ReservationDao persistence;

    @Mock
    SpaceService spaceService;

    @Mock
    ActivityService activityService;

    @InjectMocks
    ReservationService service;


    private Reservation createSpaceReservation(Long id, Long userId, Long spaceId, LocalDateTime startAt, LocalDateTime endAt, ReservationStatus status) {
        Reservation reservation = new Reservation();
        reservation.setId(id);
        reservation.setUserId(userId);
        reservation.setSpaceId(spaceId);
        reservation.setType(ReservationType.SPACE);
        reservation.setStatus(status);
        reservation.setStartAt(startAt);
        reservation.setEndAt(endAt);
        return reservation;
    }
    private Reservation createActivityReservation(Long id, Long userId, Long activityId, LocalDateTime startAt, LocalDateTime endAt, ReservationStatus status) {
        Reservation reservation = new Reservation();
        reservation.setId(id);
        reservation.setUserId(userId);
        reservation.setActivityId(activityId);
        reservation.setType(ReservationType.ACTIVITY);
        reservation.setStatus(status);
        reservation.setStartAt(startAt);
        reservation.setEndAt(endAt);
        return reservation;
    }
    private void mockSpace(Long spaceId, LocalDate date) {
        when(spaceService.getOpeningTime(spaceId, date)).thenReturn(LocalTime.of(8, 0));
        when(spaceService.getClosingTime(spaceId, date)).thenReturn(LocalTime.of(22, 0));
        when(spaceService.getSlotDurationMinutes(spaceId)).thenReturn(60);
    }
    private void mockActivity(Long activityId, int capacity, LocalDateTime startAt, LocalDateTime endAt) {
        when(activityService.getActivityCapacity(activityId)).thenReturn(capacity);
        when(activityService.getActivityStartAt(activityId)).thenReturn(startAt);
        when(activityService.getActivityEndAt(activityId)).thenReturn(endAt);
    }

    // ==================== GET RESERVATION ====================
    @Test
    void testGetReservation() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation = createSpaceReservation(1L, 1L, 1L, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        when(persistence.findById(1L)).thenReturn(Optional.of(reservation));
        assertEquals(reservation, service.getReservation(1L, 1L));
        verify(persistence).findById(1L);
        verify(persistence, never()).findAll();
        verify(persistence, never()).update(any());
    }
    @Test
    void testGetNonExistingReservation() {
        when(persistence.findById(1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getReservation(1L, 1L));
    }
    @Test
    void testGetReservationOfAnotherUser() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation = createSpaceReservation(1L, 2L, 1L, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        when(persistence.findById(1L)).thenReturn(Optional.of(reservation));
        assertThrows(ResourceNotFoundException.class, () -> service.getReservation(1L, 1L));
        verify(persistence, never()).findAll();
        verify(persistence, never()).update(any());
    }
    @Test
    void testGetReservationWithInvalidId() {
        assertThrows(ResourceNotFoundException.class, () -> service.getReservation(-1L, 1L));
        verifyNoInteractions(persistence);
    }
    @Test
    void testGetReservationWithInvalidUserId() {
        assertThrows(ResourceNotFoundException.class, () -> service.getReservation(1L, -1L));
        verifyNoInteractions(persistence);
    }
    @Test
    void testReservationStatusChangesToCompleted() {
        LocalDateTime startAt = LocalDateTime.now().minusDays(1);
        Reservation reservation = createSpaceReservation(1L, 1L, 1L, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        when(persistence.findById(1L)).thenReturn(Optional.of(reservation));
        when(persistence.update(reservation)).thenReturn(true);
        Reservation result = service.getReservation(1L, 1L);
        assertEquals(ReservationStatus.COMPLETED, result.getStatus());
        verify(persistence).update(reservation);
        verify(persistence, never()).findAll();
    }
    // ==================== GET MY RESERVATIONS ====================
    @Test
    void testGetMyReservationsEmpty() {
        when(persistence.findAll()).thenReturn(List.of());
        when(persistence.findByUserId(1L)).thenReturn(List.of());
        assertEquals(List.of(), service.getMyReservations(1L, null, null, null, null));
    }
    @Test
    void testGetMyReservations() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation1 = createSpaceReservation(1L, 1L, 1L, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        Reservation reservation2 = createActivityReservation(2L, 1L, 1L, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        Reservation reservation3 = createSpaceReservation(3L, 2L, 2L, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        when(persistence.findAll()).thenReturn(List.of(reservation3, reservation2, reservation1));
        when(persistence.findByUserId(1L)).thenReturn(List.of(reservation2, reservation1));
        List<Reservation> result = service.getMyReservations(1L, null, null, null, null);
        assertEquals(List.of(reservation1, reservation2), result);
        verify(persistence).findByUserId(1L);
    }
    @Test
    void testGetMyReservationsFilterByType() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation1 = createSpaceReservation(1L, 1L, 1L, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        Reservation reservation2 = createActivityReservation(2L, 1L, 1L, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        when(persistence.findAll()).thenReturn(List.of(reservation1, reservation2));
        when(persistence.findByUserId(1L)).thenReturn(List.of(reservation1, reservation2));
        List<Reservation> result = service.getMyReservations(1L, ReservationType.SPACE, null, null, null);
        assertEquals(List.of(reservation1), result);
    }
    @Test
    void testGetMyReservationsFilterByStatus() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation1 = createSpaceReservation(1L, 1L, 1L, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        Reservation reservation2 = createSpaceReservation(2L, 1L, 2L, startAt, startAt.plusHours(1), ReservationStatus.CANCELLED);
        when(persistence.findAll()).thenReturn(List.of(reservation1, reservation2));
        when(persistence.findByUserId(1L)).thenReturn(List.of(reservation1, reservation2));
        List<Reservation> result = service.getMyReservations(1L, null, ReservationStatus.CANCELLED, null, null);
        assertEquals(List.of(reservation2), result);
    }
    @Test
    void testGetMyReservationsPagination() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation1 = createSpaceReservation(1L, 1L, 1L, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        Reservation reservation2 = createSpaceReservation(2L, 1L, 2L, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        Reservation reservation3 = createSpaceReservation(3L, 1L, 3L, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        when(persistence.findAll()).thenReturn(List.of(reservation3, reservation1, reservation2));
        when(persistence.findByUserId(1L)).thenReturn(List.of(reservation3, reservation1, reservation2));
        List<Reservation> result = service.getMyReservations(1L, null, null, 1, 1);
        assertEquals(List.of(reservation2), result);
    }
    @Test
    void testGetMyReservationsInvalidPagination() {
        assertThrows(ResourceNotFoundException.class, () -> service.getMyReservations(1L, null, null, 0, 0));
        assertThrows(ResourceNotFoundException.class, () -> service.getMyReservations(1L, null, null, 101, 0));
        assertThrows(ResourceNotFoundException.class, () -> service.getMyReservations(1L, null, null, 20, -1));
        verifyNoInteractions(persistence);
    }
    // ==================== CREATE SPACE RESERVATION ====================
    @Test
    void testCreateSpaceReservation() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalDateTime startAt = date.atTime(10, 0);
        LocalDateTime endAt = date.atTime(11, 0);
        mockSpace(1L, date);
        when(persistence.findBySpaceId(1L)).thenReturn(List.of());
        when(activityService.getScheduledActivityIds()).thenReturn(List.of());
        when(persistence.save(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation reservation = invocation.getArgument(0);
            reservation.setId(1L);
            return reservation;
        });
        Reservation result = service.createSpaceReservation(1L, 1L, startAt, endAt);
        assertNotNull(result.getId());
        assertEquals(1L, result.getUserId());
        assertEquals(1L, result.getSpaceId());
        assertEquals(ReservationType.SPACE, result.getType());
        assertEquals(ReservationStatus.CONFIRMED, result.getStatus());
        assertEquals(startAt, result.getStartAt());
        assertEquals(endAt, result.getEndAt());
        assertNotNull(result.getCreatedAt());
        verify(persistence).save(result);
    }
    @Test
    void testCreateSpaceReservationConflict() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalDateTime startAt = date.atTime(10, 0);
        LocalDateTime endAt = date.atTime(11, 0);
        Reservation existing = createSpaceReservation(1L, 2L, 1L, startAt, endAt, ReservationStatus.CONFIRMED);
        mockSpace(1L, date);
        when(persistence.findBySpaceId(1L)).thenReturn(List.of(existing));
        assertThrows(ReservationConflictException.class, () -> service.createSpaceReservation(1L, 1L, startAt, endAt));
        verify(persistence, never()).save(any());
    }
    @Test
    void testCreateSpaceReservationConflictWithActivity() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalDateTime startAt = date.atTime(10, 0);
        LocalDateTime endAt = date.atTime(11, 0);
        mockSpace(1L, date);
        when(persistence.findBySpaceId(1L)).thenReturn(List.of());
        when(activityService.getScheduledActivityIds()).thenReturn(List.of(1L));
        when(activityService.getActivitySpaceId(1L)).thenReturn(1L);
        when(activityService.getActivityStartAt(1L)).thenReturn(startAt);
        when(activityService.getActivityEndAt(1L)).thenReturn(endAt);
        assertThrows(ReservationConflictException.class, () -> service.createSpaceReservation(1L, 1L, startAt, endAt));
        verify(persistence, never()).save(any());
    }
    @Test
    void testCreateSpaceReservationAfterCancelledReservation() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalDateTime startAt = date.atTime(10, 0);
        LocalDateTime endAt = date.atTime(11, 0);
        Reservation cancelled = createSpaceReservation(1L, 2L, 1L, startAt, endAt, ReservationStatus.CANCELLED);
        mockSpace(1L, date);
        when(persistence.findBySpaceId(1L)).thenReturn(List.of(cancelled));
        when(activityService.getScheduledActivityIds()).thenReturn(List.of());
        when(persistence.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Reservation result = service.createSpaceReservation(1L, 1L, startAt, endAt);
        assertEquals(ReservationStatus.CONFIRMED, result.getStatus());
        verify(persistence).save(result);
    }
    @Test
    void testCreateSpaceReservationAdjacentTimeSlot() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalDateTime startAt = date.atTime(11, 0);
        LocalDateTime endAt = date.atTime(12, 0);
        Reservation existing = createSpaceReservation(1L, 2L, 1L, date.atTime(10, 0), startAt, ReservationStatus.CONFIRMED);
        mockSpace(1L, date);
        when(persistence.findBySpaceId(1L)).thenReturn(List.of(existing));
        when(activityService.getScheduledActivityIds()).thenReturn(List.of());
        when(persistence.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Reservation result = service.createSpaceReservation(1L, 1L, startAt, endAt);
        assertEquals(startAt, result.getStartAt());
        verify(persistence).save(result);
    }
    @Test
    void testCreateSpaceReservationInvalidId() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        assertThrows(ResourceNotFoundException.class, () -> service.createSpaceReservation(1L, -1L, startAt, startAt.plusHours(1)));
        verifyNoInteractions(persistence, spaceService, activityService);
    }
    @Test
    void testCreateSpaceReservationInPast() {
        LocalDateTime startAt = LocalDateTime.now().minusDays(1);
        assertThrows(ResourceNotFoundException.class, () -> service.createSpaceReservation(1L, 1L, startAt, startAt.plusHours(1)));
        verifyNoInteractions(persistence, spaceService, activityService);
    }
    @Test
    void testCreateSpaceReservationInvalidTimeRange() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        assertThrows(InvalidReservationException.class, () -> service.createSpaceReservation(1L, 1L, startAt, startAt.minusHours(1)));
        verifyNoInteractions(persistence, spaceService, activityService);
    }
    @Test
    void testCreateSpaceReservationOutsideOpeningHours() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalDateTime startAt = date.atTime(6, 0);
        LocalDateTime endAt = date.atTime(7, 0);
        when(spaceService.getOpeningTime(1L, date)).thenReturn(LocalTime.of(8, 0));
        when(spaceService.getClosingTime(1L, date)).thenReturn(LocalTime.of(22, 0));
        assertThrows(InvalidReservationException.class, () -> service.createSpaceReservation(1L, 1L, startAt, endAt));
        verifyNoInteractions(persistence);
    }
    @Test
    void testCreateSpaceReservationInvalidStartTime() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalDateTime startAt = date.atTime(10, 15);
        LocalDateTime endAt = date.atTime(11, 15);
        mockSpace(1L, date);
        assertThrows(ResourceNotFoundException.class, () -> service.createSpaceReservation(1L, 1L, startAt, endAt));
        verifyNoInteractions(persistence);
    }
    @Test
    void testCreateSpaceReservationInvalidDuration() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalDateTime startAt = date.atTime(10, 0);
        LocalDateTime endAt = date.atTime(10, 30);
        mockSpace(1L, date);
        assertThrows(ResourceNotFoundException.class, () -> service.createSpaceReservation(1L, 1L, startAt, endAt));
        verifyNoInteractions(persistence);
    }
    // ==================== CREATE ACTIVITY RESERVATION ====================
    @Test
    void testCreateActivityReservation() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        LocalDateTime endAt = startAt.plusHours(2);
        mockActivity(1L, 20, startAt, endAt);
        when(persistence.findByActivityId(1L)).thenReturn(List.of());
        when(persistence.save(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation reservation = invocation.getArgument(0);
            reservation.setId(1L);
            return reservation;
        });
        Reservation result = service.createActivityReservation(1L, 1L);
        assertNotNull(result.getId());
        assertEquals(1L, result.getUserId());
        assertEquals(1L, result.getActivityId());
        assertEquals(ReservationType.ACTIVITY, result.getType());
        assertEquals(ReservationStatus.CONFIRMED, result.getStatus());
        assertEquals(startAt, result.getStartAt());
        assertEquals(endAt, result.getEndAt());
        verify(persistence).save(result);
    }
    @Test
    void testCreateActivityReservationWhenFull() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        LocalDateTime endAt = startAt.plusHours(2);
        Reservation existing = createActivityReservation(1L, 2L, 1L, startAt, endAt, ReservationStatus.CONFIRMED);
        mockActivity(1L, 1, startAt, endAt);
        when(persistence.findByActivityId(1L)).thenReturn(List.of(existing));
        assertThrows(ReservationConflictException.class, () -> service.createActivityReservation(1L, 1L));
        verify(persistence, never()).save(any());
    }
    @Test
    void testCreateDuplicateActivityReservation() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        LocalDateTime endAt = startAt.plusHours(2);
        Reservation existing = createActivityReservation(1L, 1L, 1L, startAt, endAt, ReservationStatus.CONFIRMED);
        mockActivity(1L, 20, startAt, endAt);
        when(persistence.findByActivityId(1L)).thenReturn(List.of(existing));
        assertThrows(ReservationConflictException.class, () -> service.createActivityReservation(1L, 1L));
        verify(persistence, never()).save(any());
    }
    @Test
    void testCreateActivityReservationAfterCancellation() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        LocalDateTime endAt = startAt.plusHours(2);
        Reservation cancelled = createActivityReservation(1L, 1L, 1L, startAt, endAt, ReservationStatus.CANCELLED);
        mockActivity(1L, 1, startAt, endAt);
        when(persistence.findByActivityId(1L)).thenReturn(List.of(cancelled));
        when(persistence.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Reservation result = service.createActivityReservation(1L, 1L);
        assertEquals(ReservationStatus.CONFIRMED, result.getStatus());
        verify(persistence).save(result);
    }
    @Test
    void testCreateActivityReservationAlreadyStarted() {
        LocalDateTime startAt = LocalDateTime.now().minusHours(1);
        LocalDateTime endAt = startAt.plusHours(2);
        mockActivity(1L, 20, startAt, endAt);
        assertThrows(ReservationConflictException.class, () -> service.createActivityReservation(1L, 1L));
        verifyNoInteractions(persistence);
    }
    @Test
    void testCreateActivityReservationInvalidId() {
        assertThrows(ResourceNotFoundException.class, () -> service.createActivityReservation(1L, -1L));
        verifyNoInteractions(persistence, activityService);
    }
    // ==================== CANCEL RESERVATION ====================
    @Test
    void testCancelReservation() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation = createSpaceReservation(1L, 1L, 1L, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        when(persistence.findById(1L)).thenReturn(Optional.of(reservation));
        when(persistence.update(reservation)).thenReturn(true);
        service.cancelReservation(1L, 1L);
        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
        verify(persistence).update(reservation);
    }
    @Test
    void testCancelAlreadyCancelledReservation() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation = createSpaceReservation(1L, 1L, 1L, startAt, startAt.plusHours(1), ReservationStatus.CANCELLED);
        when(persistence.findById(1L)).thenReturn(Optional.of(reservation));
        assertDoesNotThrow(() -> service.cancelReservation(1L, 1L));
        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
        verify(persistence, never()).update(any());
    }
    @Test
    void testCancelCompletedReservation() {
        LocalDateTime startAt = LocalDateTime.now().minusDays(1);
        Reservation reservation = createSpaceReservation(1L, 1L, 1L, startAt, startAt.plusHours(1), ReservationStatus.COMPLETED);
        when(persistence.findById(1L)).thenReturn(Optional.of(reservation));
        assertThrows(ReservationConflictException.class, () -> service.cancelReservation(1L, 1L));
        verify(persistence, never()).update(any());
    }
    @Test
    void testCancelStartedReservation() {
        LocalDateTime startAt = LocalDateTime.now().minusHours(1);
        LocalDateTime endAt = LocalDateTime.now().plusHours(1);
        Reservation reservation = createSpaceReservation(1L, 1L, 1L, startAt, endAt, ReservationStatus.CONFIRMED);
        when(persistence.findById(1L)).thenReturn(Optional.of(reservation));
        assertThrows(ReservationConflictException.class, () -> service.cancelReservation(1L, 1L));
        verify(persistence, never()).update(any());
    }
    @Test
    void testCancelNonExistingReservation() {
        when(persistence.findById(1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.cancelReservation(1L, 1L));
        verify(persistence, never()).update(any());
    }
    // ==================== UPDATE RESERVATION ====================
    @Test
    void testUpdateReservation() {
        LocalDate date = LocalDate.now().plusDays(1);
        Reservation reservation = createSpaceReservation(1L, 1L, 1L, date.atTime(10, 0), date.atTime(11, 0), ReservationStatus.CONFIRMED);
        LocalDateTime newStartAt = date.atTime(11, 0);
        LocalDateTime newEndAt = date.atTime(12, 0);
        when(persistence.findById(1L)).thenReturn(Optional.of(reservation));
        when(persistence.findBySpaceId(1L)).thenReturn(List.of(reservation));
        when(activityService.getScheduledActivityIds()).thenReturn(List.of());
        when(persistence.update(reservation)).thenReturn(true);
        mockSpace(1L, date);
        Reservation result = service.updateReservation(1L, newStartAt, newEndAt, 1L);
        assertEquals(newStartAt, result.getStartAt());
        assertEquals(newEndAt, result.getEndAt());
        assertEquals(1L, result.getId());
        assertEquals(ReservationStatus.CONFIRMED, result.getStatus());
        verify(persistence).update(reservation);
    }
    @Test
    void testUpdateReservationToSameTimeSlot() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalDateTime startAt = date.atTime(10, 0);
        LocalDateTime endAt = date.atTime(11, 0);
        Reservation reservation = createSpaceReservation(1L, 1L, 1L, startAt, endAt, ReservationStatus.CONFIRMED);
        when(persistence.findById(1L)).thenReturn(Optional.of(reservation));
        when(persistence.findBySpaceId(1L)).thenReturn(List.of(reservation));
        when(activityService.getScheduledActivityIds()).thenReturn(List.of());
        when(persistence.update(reservation)).thenReturn(true);
        mockSpace(1L, date);
        Reservation result = service.updateReservation(1L, startAt, endAt, 1L);
        assertEquals(startAt, result.getStartAt());
        assertEquals(endAt, result.getEndAt());
        verify(persistence).update(reservation);
    }
    @Test
    void testUpdateReservationConflict() {
        LocalDate date = LocalDate.now().plusDays(1);
        Reservation reservation1 = createSpaceReservation(1L, 1L, 1L, date.atTime(10, 0), date.atTime(11, 0), ReservationStatus.CONFIRMED);
        Reservation reservation2 = createSpaceReservation(2L, 2L, 1L, date.atTime(11, 0), date.atTime(12, 0), ReservationStatus.CONFIRMED);
        when(persistence.findById(1L)).thenReturn(Optional.of(reservation1));
        when(persistence.findBySpaceId(1L)).thenReturn(List.of(reservation1, reservation2));
        mockSpace(1L, date);
        assertThrows(ReservationConflictException.class, () -> service.updateReservation(1L, date.atTime(11, 0), date.atTime(12, 0), 1L));
        assertEquals(date.atTime(10, 0), reservation1.getStartAt());
        assertEquals(date.atTime(11, 0), reservation1.getEndAt());
        verify(persistence, never()).update(any());
    }
    @Test
    void testUpdateActivityReservation() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation = createActivityReservation(1L, 1L, 1L, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        when(persistence.findById(1L)).thenReturn(Optional.of(reservation));
        assertThrows(ReservationConflictException.class, () -> service.updateReservation(1L, startAt.plusHours(2), startAt.plusHours(3), 1L));
        verify(persistence, never()).update(any());
    }
    @Test
    void testUpdateCancelledReservation() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation = createSpaceReservation(1L, 1L, 1L, startAt, startAt.plusHours(1), ReservationStatus.CANCELLED);
        when(persistence.findById(1L)).thenReturn(Optional.of(reservation));
        assertThrows(ReservationConflictException.class, () -> service.updateReservation(1L, startAt.plusHours(2), startAt.plusHours(3), 1L));
        verify(persistence, never()).update(any());
    }
    @Test
    void testUpdateStartedReservation() {
        LocalDateTime startAt = LocalDateTime.now().minusHours(1);
        LocalDateTime endAt = LocalDateTime.now().plusHours(1);
        Reservation reservation = createSpaceReservation(1L, 1L, 1L, startAt, endAt, ReservationStatus.CONFIRMED);
        when(persistence.findById(1L)).thenReturn(Optional.of(reservation));
        assertThrows(ReservationConflictException.class, () -> service.updateReservation(1L, endAt.plusHours(1), endAt.plusHours(2), 1L));
        verify(persistence, never()).update(any());
    }
    // ==================== SPACE AVAILABILITY ====================
    @Test
    void testGetSpaceAvailability() {
        LocalDate date = LocalDate.now().plusDays(1);
        when(spaceService.getOpeningTime(1L, date)).thenReturn(LocalTime.of(8, 0));
        when(spaceService.getClosingTime(1L, date)).thenReturn(LocalTime.of(11, 0));
        when(spaceService.getSlotDurationMinutes(1L)).thenReturn(60);
        when(persistence.findBySpaceId(1L)).thenReturn(List.of());
        when(activityService.getScheduledActivityIds()).thenReturn(List.of());
        Map<String, Object> result = service.getSpaceAvailability(1L, date);
        List<Map<String, LocalDateTime>> expected = List.of(
                Map.of("startAt", date.atTime(8, 0), "endAt", date.atTime(9, 0)),
                Map.of("startAt", date.atTime(9, 0), "endAt", date.atTime(10, 0)),
                Map.of("startAt", date.atTime(10, 0), "endAt", date.atTime(11, 0))
        );
        assertEquals(1L, result.get("spaceId"));
        assertEquals(date, result.get("date"));
        assertEquals(expected, result.get("availableSlots"));
    }
    @Test
    void testGetSpaceAvailabilityWithReservationsAndActivities() {
        LocalDate date = LocalDate.now().plusDays(1);
        Reservation reservation = createSpaceReservation(1L, 1L, 1L, date.atTime(8, 0), date.atTime(9, 0), ReservationStatus.CONFIRMED);
        when(spaceService.getOpeningTime(1L, date)).thenReturn(LocalTime.of(8, 0));
        when(spaceService.getClosingTime(1L, date)).thenReturn(LocalTime.of(11, 0));
        when(spaceService.getSlotDurationMinutes(1L)).thenReturn(60);
        when(persistence.findBySpaceId(1L)).thenReturn(List.of(reservation));
        when(activityService.getScheduledActivityIds()).thenReturn(List.of(1L));
        when(activityService.getActivitySpaceId(1L)).thenReturn(1L);
        when(activityService.getActivityStartAt(1L)).thenReturn(date.atTime(9, 0));
        when(activityService.getActivityEndAt(1L)).thenReturn(date.atTime(10, 0));
        Map<String, Object> result = service.getSpaceAvailability(1L, date);
        List<Map<String, LocalDateTime>> expected = List.of(
                Map.of("startAt", date.atTime(10, 0), "endAt", date.atTime(11, 0))
        );
        assertEquals(expected, result.get("availableSlots"));
    }
    @Test
    void testGetSpaceAvailabilityWithIndependentActivity() {
        LocalDate date = LocalDate.now().plusDays(1);
        when(spaceService.getOpeningTime(1L, date)).thenReturn(LocalTime.of(8, 0));
        when(spaceService.getClosingTime(1L, date)).thenReturn(LocalTime.of(9, 0));
        when(spaceService.getSlotDurationMinutes(1L)).thenReturn(60);
        when(persistence.findBySpaceId(1L)).thenReturn(List.of());
        when(activityService.getScheduledActivityIds()).thenReturn(List.of(2L));
        when(activityService.getActivitySpaceId(2L)).thenReturn(null);
        Map<String, Object> result = service.getSpaceAvailability(1L, date);
        List<Map<String, LocalDateTime>> expected = List.of(
                Map.of("startAt", date.atTime(8, 0), "endAt", date.atTime(9, 0))
        );
        assertEquals(expected, result.get("availableSlots"));
    }
    @Test
    void testGetSpaceAvailabilityInPast() {
        assertThrows(InvalidReservationException.class, () -> service.getSpaceAvailability(1L, LocalDate.now().minusDays(1)));
        verifyNoInteractions(persistence, spaceService, activityService);
    }
    // ==================== ACTIVITY AVAILABILITY ====================
    @Test
    void testGetActivityAvailability() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation1 = createActivityReservation(1L, 1L, 1L, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        Reservation reservation2 = createActivityReservation(2L, 2L, 1L, startAt, startAt.plusHours(1), ReservationStatus.CANCELLED);
        when(activityService.getActivityCapacity(1L)).thenReturn(20);
        when(activityService.getActivityStartAt(1L)).thenReturn(startAt);
        when(persistence.findByActivityId(1L)).thenReturn(List.of(reservation1, reservation2));
        Map<String, Object> result = service.getActivityAvailability(1L);
        assertEquals(1L, result.get("activityId"));
        assertEquals(20, result.get("capacity"));
        assertEquals(1L, result.get("reservedSpots"));
        assertEquals(19L, result.get("availableSpots"));
        assertEquals(true, result.get("available"));
    }
    @Test
    void testGetActivityAvailabilityWhenFull() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation = createActivityReservation(1L, 1L, 1L, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        when(activityService.getActivityCapacity(1L)).thenReturn(1);
        when(activityService.getActivityStartAt(1L)).thenReturn(startAt);
        when(persistence.findByActivityId(1L)).thenReturn(List.of(reservation));
        Map<String, Object> result = service.getActivityAvailability(1L);
        assertEquals(0L, result.get("availableSpots"));
        assertEquals(false, result.get("available"));
    }
    @Test
    void testGetActivityAvailabilityAlreadyStarted() {
        LocalDateTime startAt = LocalDateTime.now().minusHours(1);
        when(activityService.getActivityCapacity(1L)).thenReturn(20);
        when(activityService.getActivityStartAt(1L)).thenReturn(startAt);
        when(persistence.findByActivityId(1L)).thenReturn(List.of());
        Map<String, Object> result = service.getActivityAvailability(1L);
        assertEquals(20L, result.get("availableSpots"));
        assertEquals(false, result.get("available"));
    }
    @Test
    void testGetActivityAvailabilityInvalidId() {
        assertThrows(ResourceNotFoundException.class, () -> service.getActivityAvailability(-1L));
        verifyNoInteractions(persistence, activityService);
    }
}
