package org.acme;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;
import org.acme.ReservationService;
import sporthub.reservations.api.dto.ReservationRequest;
import sporthub.reservations.api.dto.ReservationStatus;
import sporthub.reservations.api.dto.ReservationType;
import sporthub.reservations.api.dto.UpdateReservationRequest;
import sporthub.reservations.api.dto.CourtReservationRequest;
import sporthub.reservations.api.dto.ActivityReservationRequest;
import sporthub.reservations.api.generated.ReservationsApi;
import org.acme.model.Reservation;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.NoSuchElementException;


public class ReservationResource implements ReservationsApi {

    @Inject
    ReservationService reservationService;
    private static final Long USER_ID = 1L;
    private static final int CAPACITY = 20;
    private static final OffsetDateTime ACTIVITY_START = OffsetDateTime.now().plusDays(1);


    @Override
    public Response cancelReservation(Long id) {
        try {
            reservationService.cancelReservation(id);
            return Response.noContent().build();
        } catch (IllegalArgumentException e) {
            return error(400, e.getMessage());
        } catch (NoSuchElementException e) {
            return error(404, e.getMessage());
        } catch (IllegalStateException e) {
            return error(409, e.getMessage());
        }
    }

    @Override
    public Response createReservation(ReservationRequest reservationRequest) {
        try {
            Reservation reservation;
            if (reservationRequest instanceof CourtReservationRequest court) {
                reservation = reservationService.createCourtReservation(
                        USER_ID,
                        court.getCourtId(),
                        court.getStartAt(),
                        court.getEndAt()
                );
            } else if (reservationRequest instanceof ActivityReservationRequest activity) {
                reservation = reservationService.createActivityReservation(
                        USER_ID,
                        activity.getActivityId(),
                        CAPACITY,
                        ACTIVITY_START,
                        ACTIVITY_START.plusHours(1)
                );
            } else {
                return error(400, "Invalid reservation type");
            }
            return Response.status(201).entity(reservation).build();
        } catch (IllegalArgumentException e) {
            return error(400, e.getMessage());
        } catch (IllegalStateException e) {
            return error(409, e.getMessage());
        }
    }

    @Override
    public Response getActivityAvailability(Long activityId) {
        try {
            return Response.ok(
                    reservationService.getActivityAvailability(activityId, CAPACITY)
            ).build();
        } catch (IllegalArgumentException e) {
            return error(400, e.getMessage());
        }
    }

    @Override
    public Response getCourtAvailability(Long courtId, LocalDate date) {
        try {
            return Response.ok(
                    reservationService.getCourtAvailability(courtId, date)
            ).build();
        } catch (IllegalArgumentException e) {
            return error(400, e.getMessage());
        }
    }

    @Override
    public Response getMyReservations(ReservationType type, ReservationStatus status, Integer limit, Integer offset) {
        try {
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
        } catch (IllegalArgumentException e) {
            return error(400, e.getMessage());
        }
    }

    @Override
    public Response getReservation(Long id) {
        try {
            return Response.ok(reservationService.getReservation(id)).build();
        } catch (IllegalArgumentException e) {
            return error(400, e.getMessage());
        } catch (NoSuchElementException e) {
            return error(404, e.getMessage());
        }
    }

    @Override
    public Response updateReservation(Long id, UpdateReservationRequest updateReservationRequest) {
        try {
            if (updateReservationRequest == null) {
                return error(400, "Reservation data is required");
            }
            return Response.ok(
                    reservationService.updateReservation(
                            id,
                            updateReservationRequest.getStartAt(),
                            updateReservationRequest.getEndAt()
                    )
            ).build();
        } catch (IllegalArgumentException e) {
            return error(400, e.getMessage());
        } catch (NoSuchElementException e) {
            return error(404, e.getMessage());
        } catch (IllegalStateException e) {
            return error(409, e.getMessage());
        }
    }


    private Response error(int status, String message) {
        return Response.status(status)
                .entity(Map.of("status", status, "message", message))
                .build();
    }
}