package si.sporthub.reservation.api;

import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import si.sporthub.reservation.persistence.model.Reservation;
import si.sporthub.reservation.persistence.model.ReservationStatus;
import si.sporthub.reservation.persistence.model.ReservationType;
import si.sporthub.reservation.services.ReservationService;
import sporthub.reservations.api.dto.SpaceReservationRequest;
import sporthub.reservations.api.dto.UpdateReservationRequest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationResourceTest {

    private static final UUID USER_ID = UUID.fromString("00000002-0000-8000-8000-000000000001");
    private static final UUID RESERVATION_ID = UUID.fromString("00000001-0000-8000-8000-00000000000a");
    private static final UUID SPACE_ID = UUID.fromString("00000003-0000-8000-8000-000000000002");
    private static final LocalDateTime START_AT = LocalDateTime.of(2027, 1, 15, 10, 0);
    private static final LocalDateTime END_AT = START_AT.plusHours(1);

    @Mock
    ReservationService service;

    @InjectMocks
    ReservationResource resource;

    @Test
    void testGetReservation() {
        when(service.getReservation(RESERVATION_ID, USER_ID)).thenReturn(reservation());

        Response response = resource.getReservation(RESERVATION_ID);
        var result = (sporthub.reservations.api.dto.Reservation) response.getEntity();

        assertEquals(200, response.getStatus());
        assertEquals(RESERVATION_ID, result.getId());
        assertEquals(sporthub.reservations.api.dto.ReservationStatus.CONFIRMED, result.getStatus());
    }

    @Test
    void testCreateSpaceReservation() {
        var request = new SpaceReservationRequest()
                .type(SpaceReservationRequest.TypeEnum.SPACE)
                .spaceId(SPACE_ID)
                .startAt(START_AT)
                .endAt(END_AT);

        when(service.createReservation(eq(USER_ID), argThat(input ->
                input.getType() == ReservationType.SPACE
                        && SPACE_ID.equals(input.getSpaceId())
                        && START_AT.equals(input.getStartAt())
                        && END_AT.equals(input.getEndAt()))))
                .thenReturn(reservation());

        Response response = resource.createReservation(request);
        var result = (sporthub.reservations.api.dto.Reservation) response.getEntity();

        assertEquals(201, response.getStatus());
        assertEquals(RESERVATION_ID, result.getId());
        assertEquals(SPACE_ID, result.getSpaceId());
    }

    @Test
    void testGetMyReservations() {
        when(service.getMyReservations(
                USER_ID, ReservationType.SPACE, ReservationStatus.CONFIRMED, 20, 0))
                .thenReturn(List.of(reservation()));

        Response response = resource.getMyReservations(
                sporthub.reservations.api.dto.ReservationType.SPACE,
                sporthub.reservations.api.dto.ReservationStatus.CONFIRMED, 20, 0);
        var result = (List<?>) response.getEntity();

        assertEquals(200, response.getStatus());
        assertEquals(1, result.size());
        assertEquals(RESERVATION_ID,
                ((sporthub.reservations.api.dto.Reservation) result.getFirst()).getId());
    }

    @Test
    void testUpdateReservation() {
        var request = new UpdateReservationRequest().startAt(START_AT).endAt(END_AT);
        when(service.updateReservation(eq(RESERVATION_ID), argThat(input ->
                START_AT.equals(input.getStartAt()) && END_AT.equals(input.getEndAt())), eq(USER_ID)))
                .thenReturn(reservation());

        Response response = resource.updateReservation(RESERVATION_ID, request);
        var result = (sporthub.reservations.api.dto.Reservation) response.getEntity();

        assertEquals(200, response.getStatus());
        assertEquals(START_AT, result.getStartAt());
        assertEquals(END_AT, result.getEndAt());
    }

    @Test
    void testCancelReservation() {
        Response response = resource.cancelReservation(RESERVATION_ID);

        assertEquals(204, response.getStatus());
        verify(service).cancelReservation(RESERVATION_ID, USER_ID);
    }

    @Test
    void testGetSpaceAvailability() {
        LocalDate date = START_AT.toLocalDate();
        Map<String, Object> availability = Map.of("spaceId", SPACE_ID, "date", date);
        when(service.getSpaceAvailability(SPACE_ID, date)).thenReturn(availability);

        Response response = resource.getSpaceAvailability(SPACE_ID, date);

        assertEquals(200, response.getStatus());
        assertEquals(availability, response.getEntity());
    }

    @Test
    void testGetActivityAvailability() {
        UUID activityId = UUID.fromString("00000004-0000-8000-8000-000000000003");
        Map<String, Object> availability = Map.of("activityId", activityId, "availableSpots", 4L);
        when(service.getActivityAvailability(activityId)).thenReturn(availability);

        Response response = resource.getActivityAvailability(activityId);

        assertEquals(200, response.getStatus());
        assertEquals(availability, response.getEntity());
    }

    private Reservation reservation() {
        Reservation reservation = new Reservation();
        reservation.setId(RESERVATION_ID);
        reservation.setUserId(USER_ID);
        reservation.setSpaceId(SPACE_ID);
        reservation.setType(ReservationType.SPACE);
        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservation.setStartAt(START_AT);
        reservation.setEndAt(END_AT);
        reservation.setCreatedAt(START_AT.minusDays(1));
        return reservation;
    }
}