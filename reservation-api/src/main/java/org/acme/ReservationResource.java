package org.acme;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;
import sporthub.reservations.api.dto.ReservationRequest;
import sporthub.reservations.api.dto.ReservationStatus;
import sporthub.reservations.api.dto.ReservationType;
import sporthub.reservations.api.dto.UpdateReservationRequest;
import sporthub.reservations.api.dto.SpaceReservationRequest;
import sporthub.reservations.api.dto.ActivityReservationRequest;
import sporthub.reservations.api.generated.ReservationsApi;
import org.acme.model.Reservation;
import java.time.LocalDate;
import java.time.OffsetDateTime;



public class ReservationResource implements ReservationsApi {

    @Inject
    ReservationService reservationService;
    private static final Long USER_ID = 1L;
    private static final int CAPACITY = 20;
    private static final OffsetDateTime ACTIVITY_START = OffsetDateTime.now().plusDays(1);


    @Override
    public Response cancelReservation(Long id) {
        reservationService.cancelReservation(id,USER_ID);
        return Response.noContent().build();
    }

    @Override
    public Response createReservation(ReservationRequest reservationRequest) {

        Reservation reservation;
        if (reservationRequest instanceof SpaceReservationRequest space) {
            reservation = reservationService.createSpaceReservation(
                    USER_ID,
                    space.getSpaceId(),
                    space.getStartAt(),
                    space.getEndAt()
            );
        } else if (reservationRequest instanceof ActivityReservationRequest activity) {
            reservation = reservationService.createActivityReservation(
                    USER_ID,
                    activity.getActivityId()
            );
        } else {
            throw new IllegalArgumentException("Invalid reservation type");
        }
        return Response.status(201).entity(reservation).build();

    }

    @Override
    public Response getActivityAvailability(Long activityId) {

        return Response.ok(
                reservationService.getActivityAvailability(activityId)
        ).build();

    }

    @Override
    public Response getSpaceAvailability(Long spaceId, LocalDate date) {

        return Response.ok(
                reservationService.getSpaceAvailability(spaceId, date)
        ).build();

    }

    @Override
    public Response getMyReservations(ReservationType type, ReservationStatus status, Integer limit, Integer offset) {

        org.acme.model.ReservationType domainType = null;
        org.acme.model.ReservationStatus domainStatus = null;
        if (type != null) {
            domainType = org.acme.model.ReservationType.valueOf(type.name());
        }
        if (status != null) {
            domainStatus = org.acme.model.ReservationStatus.valueOf(status.name());
        }
        return Response.ok(
                reservationService.getMyReservations(USER_ID, domainType, domainStatus, limit, offset)
        ).build();

    }

    @Override
    public Response getReservation(Long id) {
        return Response.ok(reservationService.getReservation(id,USER_ID)).build();
    }

    @Override
    public Response updateReservation(Long id, UpdateReservationRequest updateReservationRequest) {

        if (updateReservationRequest == null) {
            throw new IllegalArgumentException("Request body is required");
        }

        return Response.ok(
                reservationService.updateReservation(
                        id,
                        updateReservationRequest.getStartAt(),
                        updateReservationRequest.getEndAt(),
                        USER_ID
                )
        ).build();

    }

}