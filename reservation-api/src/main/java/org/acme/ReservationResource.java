package org.acme;

import jakarta.ws.rs.core.Response;
import sporthub.reservations.api.dto.ReservationRequest;
import sporthub.reservations.api.dto.ReservationStatus;
import sporthub.reservations.api.dto.ReservationType;
import sporthub.reservations.api.dto.UpdateReservationRequest;
import sporthub.reservations.api.generated.ReservationsApi;

import java.time.LocalDate;

public class ReservationResource implements ReservationsApi {

    @Override
    public Response cancelReservation(Long id) {
        return Response.status(Response.Status.NOT_IMPLEMENTED).build();
    }

    @Override
    public Response createReservation(ReservationRequest reservationRequest) {
        return Response.status(Response.Status.NOT_IMPLEMENTED).build();
    }

    @Override
    public Response getActivityAvailability(Long activityId) {
        return Response.status(Response.Status.NOT_IMPLEMENTED).build();
    }

    @Override
    public Response getCourtAvailability(Long courtId, LocalDate date) {
        return Response.status(Response.Status.NOT_IMPLEMENTED).build();
    }

    @Override
    public Response getMyReservations(ReservationType type, ReservationStatus status, Integer limit, Integer offset) {
        return Response.status(Response.Status.NOT_IMPLEMENTED).build();
    }

    @Override
    public Response getReservation(Long id) {
        return Response.status(Response.Status.NOT_IMPLEMENTED).build();
    }

    @Override
    public Response updateReservation(Long id, UpdateReservationRequest updateReservationRequest) {
        return Response.status(Response.Status.NOT_IMPLEMENTED).build();
    }
}