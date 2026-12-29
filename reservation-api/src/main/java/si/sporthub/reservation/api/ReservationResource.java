package si.sporthub.reservation.api;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;
import si.sporthub.reservation.api.mapper.ReservationMapper;
import si.sporthub.reservation.services.ReservationService;
import sporthub.reservations.api.dto.ReservationRequest;
import sporthub.reservations.api.dto.ReservationStatus;
import sporthub.reservations.api.dto.ReservationType;
import sporthub.reservations.api.dto.UpdateReservationRequest;
import sporthub.reservations.api.dto.SpaceReservationRequest;
import sporthub.reservations.api.dto.ActivityReservationRequest;
import sporthub.reservations.api.generated.ReservationsApi;
import si.sporthub.reservation.persistence.model.Reservation;
import java.time.LocalDate;
import java.util.UUID;



public class ReservationResource implements ReservationsApi {

    private static final UUID USER_ID = UUID.fromString("00000002-0000-8000-8000-000000000001");

    @Inject
    ReservationService reservationService;

    @Override
    public Response cancelReservation(UUID id) {
        reservationService.cancelReservation(id,USER_ID);
        return Response.noContent().build();
    }

    @Override
    public Response createReservation(ReservationRequest reservationRequest) {

        return Response.status(Response.Status.CREATED)
                .entity(ReservationMapper.toDto(reservationService.createReservation(
                        USER_ID, ReservationMapper.toModel(reservationRequest))))
                .build();

    }

    @Override
    public Response getActivityAvailability(UUID activityId) {

        return Response.ok(
                reservationService.getActivityAvailability(activityId)
        ).build();

    }

    @Override
    public Response getSpaceAvailability(UUID spaceId, LocalDate date) {

        return Response.ok(
                reservationService.getSpaceAvailability(spaceId, date)
        ).build();

    }

    @Override
    public Response getMyReservations(ReservationType type, ReservationStatus status, Integer limit, Integer offset) {

        return Response.ok(reservationService.getMyReservations(
                                USER_ID,
                                ReservationMapper.toModel(type),
                                ReservationMapper.toModel(status),
                                limit,
                                offset)
                        .stream()
                        .map(ReservationMapper::toDto)
                        .toList())
                        .build();

    }

    @Override
    public Response getReservation(UUID id) {
        return Response.ok(ReservationMapper.toDto(reservationService.getReservation(id, USER_ID)))
                    .build();
    }

    @Override
    public Response updateReservation(UUID id, UpdateReservationRequest updateReservationRequest) {
        return Response.ok(ReservationMapper.toDto(
                        reservationService.updateReservation(
                                id, ReservationMapper.toModel(updateReservationRequest), USER_ID)))
                .build();
    }

}