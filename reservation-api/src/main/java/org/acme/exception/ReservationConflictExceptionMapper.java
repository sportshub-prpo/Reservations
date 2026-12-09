package org.acme.exception;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.acme.exception.custom.ReservationConflictException;
import sporthub.reservations.api.dto.ErrorResponse;

import java.util.Map;

@Provider
public class ReservationConflictExceptionMapper implements ExceptionMapper<ReservationConflictException> {
    @Override
    public Response toResponse(ReservationConflictException e){
        ErrorResponse error = new ErrorResponse();
        error.setStatus(404);
        error.setMessage(e.getMessage());
        return Response.status(Response.Status.CONFLICT)
                .type("application/json")
                .entity(error)
                .build();
    }
}
