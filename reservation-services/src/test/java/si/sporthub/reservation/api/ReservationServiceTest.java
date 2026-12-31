package si.sporthub.reservation.api;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import si.sporthub.reservation.services.ActivityService;
import si.sporthub.reservation.services.ReservationService;
import si.sporthub.reservation.services.SpaceService;
import si.sporthub.reservation.services.exception.custom.InvalidReservationException;
import si.sporthub.reservation.persistence.model.Reservation;
import si.sporthub.reservation.persistence.model.ReservationType;
import si.sporthub.reservation.persistence.model.ReservationStatus;
import si.sporthub.reservation.services.exception.custom.ResourceNotFoundException;
import si.sporthub.reservation.services.exception.custom.ReservationConflictException;
import si.sporthub.reservation.services.model.SpaceDetails;
import si.sporthub.reservation.persistence.persistence.ReservationDao;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class ReservationServiceTest {

    private static final UUID RESERVATION_1 = UUID.fromString("00000001-0000-8000-8000-000000000001");
    private static final UUID RESERVATION_2 = UUID.fromString("00000001-0000-8000-8000-000000000002");
    private static final UUID RESERVATION_3 = UUID.fromString("00000001-0000-8000-8000-000000000003");
    private static final UUID USER_1 = UUID.fromString("00000002-0000-8000-8000-000000000001");
    private static final UUID USER_2 = UUID.fromString("00000002-0000-8000-8000-000000000002");
    private static final UUID SPACE_1 = UUID.fromString("00000003-0000-8000-8000-000000000001");
    private static final UUID SPACE_2 = UUID.fromString("00000003-0000-8000-8000-000000000002");
    private static final UUID SPACE_3 = UUID.fromString("00000003-0000-8000-8000-000000000003");
    private static final UUID ACTIVITY_1 = UUID.fromString("00000004-0000-8000-8000-000000000001");
    private static final UUID ACTIVITY_2 = UUID.fromString("00000004-0000-8000-8000-000000000002");
    private static final UUID FACILITY_ID = UUID.fromString("00000005-0000-8000-8000-000000000002");

    @Mock
    ReservationDao persistence;

    @Mock
    SpaceService spaceService;

    @Mock
    ActivityService activityService;

    @InjectMocks
    ReservationService service;


    private Reservation createSpaceReservation(UUID id, UUID userId, UUID spaceId, LocalDateTime startAt, LocalDateTime endAt, ReservationStatus status) {
        Reservation reservation = new Reservation();
        reservation.setId(id);
        reservation.setUserId(userId);
        reservation.setSpaceId(spaceId);
        reservation.setType(ReservationType.SPACE);
        reservation.setStatus(status);
        reservation.setStartAt(startAt);
        reservation.setEndAt(endAt);
        reservation.setCreatedAt(startAt.minusDays(1));
        return reservation;
    }
    private Reservation createActivityReservation(UUID id, UUID userId, UUID activityId, LocalDateTime startAt, LocalDateTime endAt, ReservationStatus status) {
        Reservation reservation = new Reservation();
        reservation.setId(id);
        reservation.setUserId(userId);
        reservation.setActivityId(activityId);
        reservation.setType(ReservationType.ACTIVITY);
        reservation.setStatus(status);
        reservation.setStartAt(startAt);
        reservation.setEndAt(endAt);
        reservation.setCreatedAt(startAt.minusDays(1));
        return reservation;
    }

    private void mockSpace(UUID spaceId, LocalDate date) {
        mockSpace(spaceId, date, LocalTime.of(22, 0), 60);
    }

    private void mockSpace(UUID spaceId, LocalDate date, LocalTime closingTime, int slotMinutes) {
        var hours = new SpaceDetails.OpeningHours(
                date.getDayOfWeek(), LocalTime.of(8, 0), closingTime);
        var space = new SpaceDetails(spaceId, FACILITY_ID, slotMinutes, Set.of(hours));

        when(spaceService.getSpace(spaceId)).thenReturn(space);
        when(spaceService.getOpeningHours(space, date)).thenReturn(Optional.of(hours));
    }

    private void mockClosedSpace(LocalDate date) {
        var space = new SpaceDetails(SPACE_1, FACILITY_ID, 60, Set.of());

        when(spaceService.getSpace(SPACE_1)).thenReturn(space);
        when(spaceService.getOpeningHours(space, date)).thenReturn(Optional.empty());
    }

    private void mockActivity(UUID activityId, int capacity, LocalDateTime startAt, LocalDateTime endAt) {
        when(activityService.getActivityCapacity(activityId)).thenReturn(capacity);
        when(activityService.getActivityStartAt(activityId)).thenReturn(startAt);
        when(activityService.getActivityEndAt(activityId)).thenReturn(endAt);
    }

    // ==================== GET RESERVATION ====================
    @Test
    void testGetReservation() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation = createSpaceReservation(RESERVATION_1, USER_1, SPACE_1, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        when(persistence.findById(RESERVATION_1)).thenReturn(Optional.of(reservation));
        assertEquals(reservation, service.getReservation(RESERVATION_1, USER_1));
        verify(persistence).findById(RESERVATION_1);
        verify(persistence, never()).findAll();
        verify(persistence, never()).update(any());
    }
    @Test
    void testGetNonExistingReservation() {
        when(persistence.findById(RESERVATION_1)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getReservation(RESERVATION_1, USER_1));
    }
    @Test
    void testGetReservationOfAnotherUser() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation = createSpaceReservation(RESERVATION_1, USER_2, SPACE_1, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        when(persistence.findById(RESERVATION_1)).thenReturn(Optional.of(reservation));
        assertThrows(ResourceNotFoundException.class, () -> service.getReservation(RESERVATION_1, USER_1));
        verify(persistence, never()).findAll();
        verify(persistence, never()).update(any());
    }
    @Test
    void testGetReservationWithInvalidId() {
        assertThrows(ResourceNotFoundException.class, () -> service.getReservation(null, USER_1));
        verifyNoInteractions(persistence);
    }
    @Test
    void testGetReservationWithInvalidUserId() {
        assertThrows(ResourceNotFoundException.class, () -> service.getReservation(RESERVATION_1, null));
        verifyNoInteractions(persistence);
    }
    @Test
    void testReservationStatusChangesToCompleted() {
        LocalDateTime startAt = LocalDateTime.now().minusDays(1);
        Reservation reservation = createSpaceReservation(RESERVATION_1, USER_1, SPACE_1, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        when(persistence.findById(RESERVATION_1)).thenReturn(Optional.of(reservation));
        when(persistence.update(reservation)).thenReturn(true);
        Reservation result = service.getReservation(RESERVATION_1, USER_1);
        assertEquals(ReservationStatus.COMPLETED, result.getStatus());
        verify(persistence).update(reservation);
        verify(persistence, never()).findAll();
    }
    // ==================== GET MY RESERVATIONS ====================
    @Test
    void testGetMyReservationsEmpty() {
        when(persistence.findAll()).thenReturn(List.of());
        when(persistence.findByUserId(USER_1)).thenReturn(List.of());
        assertEquals(List.of(), service.getMyReservations(USER_1, null, null, null, null));
    }
    @Test
    void testGetMyReservations() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation1 = createSpaceReservation(RESERVATION_1, USER_1, SPACE_1, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        Reservation reservation2 = createActivityReservation(RESERVATION_2, USER_1, ACTIVITY_1, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        Reservation reservation3 = createSpaceReservation(RESERVATION_3, USER_2, SPACE_2, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        when(persistence.findAll()).thenReturn(List.of(reservation3, reservation2, reservation1));
        when(persistence.findByUserId(USER_1)).thenReturn(List.of(reservation2, reservation1));
        List<Reservation> result = service.getMyReservations(USER_1, null, null, null, null);
        assertEquals(List.of(reservation1, reservation2), result);
        verify(persistence).findByUserId(USER_1);
    }
    @Test
    void testGetMyReservationsFilterByType() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation1 = createSpaceReservation(RESERVATION_1, USER_1, SPACE_1, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        Reservation reservation2 = createActivityReservation(RESERVATION_2, USER_1, ACTIVITY_1, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        when(persistence.findAll()).thenReturn(List.of(reservation1, reservation2));
        when(persistence.findByUserId(USER_1)).thenReturn(List.of(reservation1, reservation2));
        List<Reservation> result = service.getMyReservations(USER_1, ReservationType.SPACE, null, null, null);
        assertEquals(List.of(reservation1), result);
    }
    @Test
    void testGetMyReservationsFilterByStatus() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation1 = createSpaceReservation(RESERVATION_1, USER_1, SPACE_1, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        Reservation reservation2 = createSpaceReservation(RESERVATION_2, USER_1, SPACE_2, startAt, startAt.plusHours(1), ReservationStatus.CANCELLED);
        when(persistence.findAll()).thenReturn(List.of(reservation1, reservation2));
        when(persistence.findByUserId(USER_1)).thenReturn(List.of(reservation1, reservation2));
        List<Reservation> result = service.getMyReservations(USER_1, null, ReservationStatus.CANCELLED, null, null);
        assertEquals(List.of(reservation2), result);
    }
    @Test
    void testGetMyReservationsPagination() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation1 = createSpaceReservation(RESERVATION_1, USER_1, SPACE_1, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        Reservation reservation2 = createSpaceReservation(RESERVATION_2, USER_1, SPACE_2, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        Reservation reservation3 = createSpaceReservation(RESERVATION_3, USER_1, SPACE_3, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        reservation3.setCreatedAt(startAt.minusDays(2));
        reservation2.setCreatedAt(startAt);
        when(persistence.findAll()).thenReturn(List.of(reservation3, reservation1, reservation2));
        when(persistence.findByUserId(USER_1)).thenReturn(List.of(reservation3, reservation1, reservation2));
        List<Reservation> result = service.getMyReservations(USER_1, null, null, 1, 1);
        assertEquals(List.of(reservation1), result);
    }
    @Test
    void testGetMyReservationsInvalidPagination() {
        assertThrows(ResourceNotFoundException.class, () -> service.getMyReservations(USER_1, null, null, 0, 0));
        assertThrows(ResourceNotFoundException.class, () -> service.getMyReservations(USER_1, null, null, 101, 0));
        assertThrows(ResourceNotFoundException.class, () -> service.getMyReservations(USER_1, null, null, 20, -1));
        verifyNoInteractions(persistence);
    }
    // ==================== CREATE SPACE RESERVATION ====================
    @Test
    void testCreateSpaceReservation() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalDateTime startAt = date.atTime(10, 0);
        LocalDateTime endAt = date.atTime(11, 0);
        mockSpace(SPACE_1, date);
        when(persistence.findBySpaceId(SPACE_1)).thenReturn(List.of());
        when(activityService.getScheduledActivityIds()).thenReturn(List.of());
        when(persistence.save(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation reservation = invocation.getArgument(0);
            reservation.setId(RESERVATION_1);
            return reservation;
        });
        Reservation result = service.createSpaceReservation(USER_1, SPACE_1, startAt, endAt);
        assertNotNull(result.getId());
        assertEquals(USER_1, result.getUserId());
        assertEquals(SPACE_1, result.getSpaceId());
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
        Reservation existing = createSpaceReservation(RESERVATION_1, USER_2, SPACE_1, startAt, endAt, ReservationStatus.CONFIRMED);
        mockSpace(SPACE_1, date);
        when(persistence.findBySpaceId(SPACE_1)).thenReturn(List.of(existing));
        assertThrows(ReservationConflictException.class, () -> service.createSpaceReservation(USER_1, SPACE_1, startAt, endAt));
        verify(persistence, never()).save(any());
    }
    @Test
    void testCreateSpaceReservationConflictWithActivity() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalDateTime startAt = date.atTime(10, 0);
        LocalDateTime endAt = date.atTime(11, 0);
        mockSpace(SPACE_1, date);
        when(persistence.findBySpaceId(SPACE_1)).thenReturn(List.of());
        when(activityService.getScheduledActivityIds()).thenReturn(List.of(ACTIVITY_1));
        when(activityService.getActivitySpaceId(ACTIVITY_1)).thenReturn(SPACE_1);
        when(activityService.getActivityStartAt(ACTIVITY_1)).thenReturn(startAt);
        when(activityService.getActivityEndAt(ACTIVITY_1)).thenReturn(endAt);
        assertThrows(ReservationConflictException.class, () -> service.createSpaceReservation(USER_1, SPACE_1, startAt, endAt));
        verify(persistence, never()).save(any());
    }
    @Test
    void testCreateSpaceReservationAfterCancelledReservation() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalDateTime startAt = date.atTime(10, 0);
        LocalDateTime endAt = date.atTime(11, 0);
        Reservation cancelled = createSpaceReservation(RESERVATION_1, USER_2, SPACE_1, startAt, endAt, ReservationStatus.CANCELLED);
        mockSpace(SPACE_1, date);
        when(persistence.findBySpaceId(SPACE_1)).thenReturn(List.of(cancelled));
        when(activityService.getScheduledActivityIds()).thenReturn(List.of());
        when(persistence.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Reservation result = service.createSpaceReservation(USER_1, SPACE_1, startAt, endAt);
        assertEquals(ReservationStatus.CONFIRMED, result.getStatus());
        verify(persistence).save(result);
    }
    @Test
    void testCreateSpaceReservationAdjacentTimeSlot() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalDateTime startAt = date.atTime(11, 0);
        LocalDateTime endAt = date.atTime(12, 0);
        Reservation existing = createSpaceReservation(RESERVATION_1, USER_2, SPACE_1, date.atTime(10, 0), startAt, ReservationStatus.CONFIRMED);
        mockSpace(SPACE_1, date);
        when(persistence.findBySpaceId(SPACE_1)).thenReturn(List.of(existing));
        when(activityService.getScheduledActivityIds()).thenReturn(List.of());
        when(persistence.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Reservation result = service.createSpaceReservation(USER_1, SPACE_1, startAt, endAt);
        assertEquals(startAt, result.getStartAt());
        verify(persistence).save(result);
    }
    @Test
    void testCreateSpaceReservationInvalidId() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        assertThrows(ResourceNotFoundException.class, () -> service.createSpaceReservation(USER_1, null, startAt, startAt.plusHours(1)));
        verifyNoInteractions(persistence, spaceService, activityService);
    }
    @Test
    void testCreateSpaceReservationInPast() {
        LocalDateTime startAt = LocalDateTime.now().minusDays(1);
        assertThrows(ResourceNotFoundException.class, () -> service.createSpaceReservation(USER_1, SPACE_1, startAt, startAt.plusHours(1)));
        verifyNoInteractions(persistence, spaceService, activityService);
    }
    @Test
    void testCreateSpaceReservationInvalidTimeRange() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        assertThrows(InvalidReservationException.class, () -> service.createSpaceReservation(USER_1, SPACE_1, startAt, startAt.minusHours(1)));
        verifyNoInteractions(persistence, spaceService, activityService);
    }
    @Test
    void testCreateSpaceReservationOutsideOpeningHours() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalDateTime startAt = date.atTime(6, 0);
        LocalDateTime endAt = date.atTime(7, 0);
        mockSpace(SPACE_1, date);
        assertThrows(InvalidReservationException.class, () -> service.createSpaceReservation(USER_1, SPACE_1, startAt, endAt));
        verifyNoInteractions(persistence);
    }
    @Test
    void testCreateSpaceReservationWhenClosed() {
        LocalDate date = LocalDate.now().plusDays(1);
        mockClosedSpace(date);

        assertThrows(InvalidReservationException.class,
                () -> service.createSpaceReservation(USER_1, SPACE_1, date.atTime(10, 0), date.atTime(11, 0)));
        verifyNoInteractions(persistence, activityService);
    }
    @Test
    void testCreateSpaceReservationInvalidStartTime() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalDateTime startAt = date.atTime(10, 15);
        LocalDateTime endAt = date.atTime(11, 15);
        mockSpace(SPACE_1, date);
        assertThrows(ResourceNotFoundException.class, () -> service.createSpaceReservation(USER_1, SPACE_1, startAt, endAt));
        verifyNoInteractions(persistence);
    }
    @Test
    void testCreateSpaceReservationInvalidDuration() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalDateTime startAt = date.atTime(10, 0);
        LocalDateTime endAt = date.atTime(10, 30);
        mockSpace(SPACE_1, date);
        assertThrows(ResourceNotFoundException.class, () -> service.createSpaceReservation(USER_1, SPACE_1, startAt, endAt));
        verifyNoInteractions(persistence);
    }
    // ==================== CREATE ACTIVITY RESERVATION ====================
    @Test
    void testCreateActivityReservation() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        LocalDateTime endAt = startAt.plusHours(2);
        mockActivity(ACTIVITY_1, 20, startAt, endAt);
        when(persistence.findByActivityId(ACTIVITY_1)).thenReturn(List.of());
        when(persistence.save(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation reservation = invocation.getArgument(0);
            reservation.setId(RESERVATION_1);
            return reservation;
        });
        Reservation result = service.createActivityReservation(USER_1, ACTIVITY_1);
        assertNotNull(result.getId());
        assertEquals(USER_1, result.getUserId());
        assertEquals(ACTIVITY_1, result.getActivityId());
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
        Reservation existing = createActivityReservation(RESERVATION_1, USER_2, ACTIVITY_1, startAt, endAt, ReservationStatus.CONFIRMED);
        mockActivity(ACTIVITY_1, 1, startAt, endAt);
        when(persistence.findByActivityId(ACTIVITY_1)).thenReturn(List.of(existing));
        assertThrows(ReservationConflictException.class, () -> service.createActivityReservation(USER_1, ACTIVITY_1));
        verify(persistence, never()).save(any());
    }
    @Test
    void testCreateDuplicateActivityReservation() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        LocalDateTime endAt = startAt.plusHours(2);
        Reservation existing = createActivityReservation(RESERVATION_1, USER_1, ACTIVITY_1, startAt, endAt, ReservationStatus.CONFIRMED);
        mockActivity(ACTIVITY_1, 20, startAt, endAt);
        when(persistence.findByActivityId(ACTIVITY_1)).thenReturn(List.of(existing));
        assertThrows(ReservationConflictException.class, () -> service.createActivityReservation(USER_1, ACTIVITY_1));
        verify(persistence, never()).save(any());
    }
    @Test
    void testCreateActivityReservationAfterCancellation() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        LocalDateTime endAt = startAt.plusHours(2);
        Reservation cancelled = createActivityReservation(RESERVATION_1, USER_1, ACTIVITY_1, startAt, endAt, ReservationStatus.CANCELLED);
        mockActivity(ACTIVITY_1, 1, startAt, endAt);
        when(persistence.findByActivityId(ACTIVITY_1)).thenReturn(List.of(cancelled));
        when(persistence.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Reservation result = service.createActivityReservation(USER_1, ACTIVITY_1);
        assertEquals(ReservationStatus.CONFIRMED, result.getStatus());
        verify(persistence).save(result);
    }
    @Test
    void testCreateActivityReservationAlreadyStarted() {
        LocalDateTime startAt = LocalDateTime.now().minusHours(1);
        LocalDateTime endAt = startAt.plusHours(2);
        mockActivity(ACTIVITY_1, 20, startAt, endAt);
        assertThrows(ReservationConflictException.class, () -> service.createActivityReservation(USER_1, ACTIVITY_1));
        verifyNoInteractions(persistence);
    }
    @Test
    void testCreateActivityReservationInvalidId() {
        assertThrows(ResourceNotFoundException.class, () -> service.createActivityReservation(USER_1, null));
        verifyNoInteractions(persistence, activityService);
    }
    // ==================== CANCEL RESERVATION ====================
    @Test
    void testCancelReservation() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation = createSpaceReservation(RESERVATION_1, USER_1, SPACE_1, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        when(persistence.findById(RESERVATION_1)).thenReturn(Optional.of(reservation));
        when(persistence.update(reservation)).thenReturn(true);
        service.cancelReservation(RESERVATION_1, USER_1);
        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
        verify(persistence).update(reservation);
    }
    @Test
    void testCancelAlreadyCancelledReservation() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation = createSpaceReservation(RESERVATION_1, USER_1, SPACE_1, startAt, startAt.plusHours(1), ReservationStatus.CANCELLED);
        when(persistence.findById(RESERVATION_1)).thenReturn(Optional.of(reservation));
        assertDoesNotThrow(() -> service.cancelReservation(RESERVATION_1, USER_1));
        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
        verify(persistence, never()).update(any());
    }
    @Test
    void testCancelCompletedReservation() {
        LocalDateTime startAt = LocalDateTime.now().minusDays(1);
        Reservation reservation = createSpaceReservation(RESERVATION_1, USER_1, SPACE_1, startAt, startAt.plusHours(1), ReservationStatus.COMPLETED);
        when(persistence.findById(RESERVATION_1)).thenReturn(Optional.of(reservation));
        assertThrows(ReservationConflictException.class, () -> service.cancelReservation(RESERVATION_1, USER_1));
        verify(persistence, never()).update(any());
    }
    @Test
    void testCancelStartedReservation() {
        LocalDateTime startAt = LocalDateTime.now().minusHours(1);
        LocalDateTime endAt = LocalDateTime.now().plusHours(1);
        Reservation reservation = createSpaceReservation(RESERVATION_1, USER_1, SPACE_1, startAt, endAt, ReservationStatus.CONFIRMED);
        when(persistence.findById(RESERVATION_1)).thenReturn(Optional.of(reservation));
        assertThrows(ReservationConflictException.class, () -> service.cancelReservation(RESERVATION_1, USER_1));
        verify(persistence, never()).update(any());
    }
    @Test
    void testCancelNonExistingReservation() {
        when(persistence.findById(RESERVATION_1)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.cancelReservation(RESERVATION_1, USER_1));
        verify(persistence, never()).update(any());
    }
    // ==================== UPDATE RESERVATION ====================
    @Test
    void testUpdateReservation() {
        LocalDate date = LocalDate.now().plusDays(1);
        Reservation reservation = createSpaceReservation(RESERVATION_1, USER_1, SPACE_1, date.atTime(10, 0), date.atTime(11, 0), ReservationStatus.CONFIRMED);
        LocalDateTime newStartAt = date.atTime(11, 0);
        LocalDateTime newEndAt = date.atTime(12, 0);
        when(persistence.findById(RESERVATION_1)).thenReturn(Optional.of(reservation));
        when(persistence.findBySpaceId(SPACE_1)).thenReturn(List.of(reservation));
        when(activityService.getScheduledActivityIds()).thenReturn(List.of());
        when(persistence.update(reservation)).thenReturn(true);
        mockSpace(SPACE_1, date);
        Reservation result = service.updateReservation(RESERVATION_1, newStartAt, newEndAt, USER_1);
        assertEquals(newStartAt, result.getStartAt());
        assertEquals(newEndAt, result.getEndAt());
        assertEquals(RESERVATION_1, result.getId());
        assertEquals(ReservationStatus.CONFIRMED, result.getStatus());
        verify(persistence).update(reservation);
    }
    @Test
    void testUpdateReservationToSameTimeSlot() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalDateTime startAt = date.atTime(10, 0);
        LocalDateTime endAt = date.atTime(11, 0);
        Reservation reservation = createSpaceReservation(RESERVATION_1, USER_1, SPACE_1, startAt, endAt, ReservationStatus.CONFIRMED);
        when(persistence.findById(RESERVATION_1)).thenReturn(Optional.of(reservation));
        when(persistence.findBySpaceId(SPACE_1)).thenReturn(List.of(reservation));
        when(activityService.getScheduledActivityIds()).thenReturn(List.of());
        when(persistence.update(reservation)).thenReturn(true);
        mockSpace(SPACE_1, date);
        Reservation result = service.updateReservation(RESERVATION_1, startAt, endAt, USER_1);
        assertEquals(startAt, result.getStartAt());
        assertEquals(endAt, result.getEndAt());
        verify(persistence).update(reservation);
    }
    @Test
    void testUpdateReservationConflict() {
        LocalDate date = LocalDate.now().plusDays(1);
        Reservation reservation1 = createSpaceReservation(RESERVATION_1, USER_1, SPACE_1, date.atTime(10, 0), date.atTime(11, 0), ReservationStatus.CONFIRMED);
        Reservation reservation2 = createSpaceReservation(RESERVATION_2, USER_2, SPACE_1, date.atTime(11, 0), date.atTime(12, 0), ReservationStatus.CONFIRMED);
        when(persistence.findById(RESERVATION_1)).thenReturn(Optional.of(reservation1));
        when(persistence.findBySpaceId(SPACE_1)).thenReturn(List.of(reservation1, reservation2));
        mockSpace(SPACE_1, date);
        assertThrows(ReservationConflictException.class, () -> service.updateReservation(RESERVATION_1, date.atTime(11, 0), date.atTime(12, 0), USER_1));
        assertEquals(date.atTime(10, 0), reservation1.getStartAt());
        assertEquals(date.atTime(11, 0), reservation1.getEndAt());
        verify(persistence, never()).update(any());
    }
    @Test
    void testUpdateActivityReservation() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation = createActivityReservation(RESERVATION_1, USER_1, ACTIVITY_1, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        when(persistence.findById(RESERVATION_1)).thenReturn(Optional.of(reservation));
        assertThrows(ReservationConflictException.class, () -> service.updateReservation(RESERVATION_1, startAt.plusHours(2), startAt.plusHours(3), USER_1));
        verify(persistence, never()).update(any());
    }
    @Test
    void testUpdateCancelledReservation() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation = createSpaceReservation(RESERVATION_1, USER_1, SPACE_1, startAt, startAt.plusHours(1), ReservationStatus.CANCELLED);
        when(persistence.findById(RESERVATION_1)).thenReturn(Optional.of(reservation));
        assertThrows(ReservationConflictException.class, () -> service.updateReservation(RESERVATION_1, startAt.plusHours(2), startAt.plusHours(3), USER_1));
        verify(persistence, never()).update(any());
    }
    @Test
    void testUpdateStartedReservation() {
        LocalDateTime startAt = LocalDateTime.now().minusHours(1);
        LocalDateTime endAt = LocalDateTime.now().plusHours(1);
        Reservation reservation = createSpaceReservation(RESERVATION_1, USER_1, SPACE_1, startAt, endAt, ReservationStatus.CONFIRMED);
        when(persistence.findById(RESERVATION_1)).thenReturn(Optional.of(reservation));
        assertThrows(ReservationConflictException.class, () -> service.updateReservation(RESERVATION_1, endAt.plusHours(1), endAt.plusHours(2), USER_1));
        verify(persistence, never()).update(any());
    }
    // ==================== SPACE AVAILABILITY ====================
    @Test
    void testGetSpaceAvailability() {
        LocalDate date = LocalDate.now().plusDays(1);
        mockSpace(SPACE_1, date, LocalTime.of(9, 30), 30);
        when(persistence.findBySpaceId(SPACE_1)).thenReturn(List.of());
        when(activityService.getScheduledActivityIds()).thenReturn(List.of());
        Map<String, Object> result = service.getSpaceAvailability(SPACE_1, date);
        List<Map<String, LocalDateTime>> expected = List.of(
                Map.of("startAt", date.atTime(8, 0), "endAt", date.atTime(8, 30)),
                Map.of("startAt", date.atTime(8, 30), "endAt", date.atTime(9, 0)),
                Map.of("startAt", date.atTime(9, 0), "endAt", date.atTime(9, 30))
        );
        assertEquals(SPACE_1, result.get("spaceId"));
        assertEquals(FACILITY_ID, result.get("facilityId"));
        assertEquals(date, result.get("date"));
        assertEquals(expected, result.get("availableSlots"));
    }
    @Test
    void testGetSpaceAvailabilityWhenClosed() {
        LocalDate date = LocalDate.now().plusDays(1);
        mockClosedSpace(date);

        Map<String, Object> result = service.getSpaceAvailability(SPACE_1, date);

        assertEquals(List.of(), result.get("availableSlots"));
        verifyNoInteractions(persistence, activityService);
    }
    @Test
    void testGetSpaceAvailabilityWithReservationsAndActivities() {
        LocalDate date = LocalDate.now().plusDays(1);
        Reservation reservation = createSpaceReservation(RESERVATION_1, USER_1, SPACE_1, date.atTime(8, 0), date.atTime(9, 0), ReservationStatus.CONFIRMED);
        mockSpace(SPACE_1, date, LocalTime.of(11, 0), 60);
        when(persistence.findBySpaceId(SPACE_1)).thenReturn(List.of(reservation));
        when(activityService.getScheduledActivityIds()).thenReturn(List.of(ACTIVITY_1));
        when(activityService.getActivitySpaceId(ACTIVITY_1)).thenReturn(SPACE_1);
        when(activityService.getActivityStartAt(ACTIVITY_1)).thenReturn(date.atTime(9, 0));
        when(activityService.getActivityEndAt(ACTIVITY_1)).thenReturn(date.atTime(10, 0));
        Map<String, Object> result = service.getSpaceAvailability(SPACE_1, date);
        List<Map<String, LocalDateTime>> expected = List.of(
                Map.of("startAt", date.atTime(10, 0), "endAt", date.atTime(11, 0))
        );
        assertEquals(expected, result.get("availableSlots"));
    }
    @Test
    void testGetSpaceAvailabilityWithIndependentActivity() {
        LocalDate date = LocalDate.now().plusDays(1);
        mockSpace(SPACE_1, date, LocalTime.of(9, 0), 60);
        when(persistence.findBySpaceId(SPACE_1)).thenReturn(List.of());
        when(activityService.getScheduledActivityIds()).thenReturn(List.of(ACTIVITY_2));
        when(activityService.getActivitySpaceId(ACTIVITY_2)).thenReturn(null);
        Map<String, Object> result = service.getSpaceAvailability(SPACE_1, date);
        List<Map<String, LocalDateTime>> expected = List.of(
                Map.of("startAt", date.atTime(8, 0), "endAt", date.atTime(9, 0))
        );
        assertEquals(expected, result.get("availableSlots"));
    }
    @Test
    void testGetSpaceAvailabilityInPast() {
        assertThrows(InvalidReservationException.class, () -> service.getSpaceAvailability(SPACE_1, LocalDate.now().minusDays(1)));
        verifyNoInteractions(persistence, spaceService, activityService);
    }
    // ==================== ACTIVITY AVAILABILITY ====================
    @Test
    void testGetActivityAvailability() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation1 = createActivityReservation(RESERVATION_1, USER_1, ACTIVITY_1, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        Reservation reservation2 = createActivityReservation(RESERVATION_2, USER_2, ACTIVITY_1, startAt, startAt.plusHours(1), ReservationStatus.CANCELLED);
        when(activityService.getActivityCapacity(ACTIVITY_1)).thenReturn(20);
        when(activityService.getActivityStartAt(ACTIVITY_1)).thenReturn(startAt);
        when(persistence.findByActivityId(ACTIVITY_1)).thenReturn(List.of(reservation1, reservation2));
        Map<String, Object> result = service.getActivityAvailability(ACTIVITY_1);
        assertEquals(ACTIVITY_1, result.get("activityId"));
        assertEquals(20, result.get("capacity"));
        assertEquals(1L, result.get("reservedSpots"));
        assertEquals(19L, result.get("availableSpots"));
        assertEquals(true, result.get("available"));
    }
    @Test
    void testGetActivityAvailabilityWhenFull() {
        LocalDateTime startAt = LocalDate.now().plusDays(1).atTime(10, 0);
        Reservation reservation = createActivityReservation(RESERVATION_1, USER_1, ACTIVITY_1, startAt, startAt.plusHours(1), ReservationStatus.CONFIRMED);
        when(activityService.getActivityCapacity(ACTIVITY_1)).thenReturn(1);
        when(activityService.getActivityStartAt(ACTIVITY_1)).thenReturn(startAt);
        when(persistence.findByActivityId(ACTIVITY_1)).thenReturn(List.of(reservation));
        Map<String, Object> result = service.getActivityAvailability(ACTIVITY_1);
        assertEquals(0L, result.get("availableSpots"));
        assertEquals(false, result.get("available"));
    }
    @Test
    void testGetActivityAvailabilityAlreadyStarted() {
        LocalDateTime startAt = LocalDateTime.now().minusHours(1);
        when(activityService.getActivityCapacity(ACTIVITY_1)).thenReturn(20);
        when(activityService.getActivityStartAt(ACTIVITY_1)).thenReturn(startAt);
        when(persistence.findByActivityId(ACTIVITY_1)).thenReturn(List.of());
        Map<String, Object> result = service.getActivityAvailability(ACTIVITY_1);
        assertEquals(20L, result.get("availableSpots"));
        assertEquals(false, result.get("available"));
    }
    @Test
    void testGetActivityAvailabilityInvalidId() {
        assertThrows(ResourceNotFoundException.class, () -> service.getActivityAvailability(null));
        verifyNoInteractions(persistence, activityService);
    }
}
