package org.acme.exception;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.acme.exception.custom.InvalidReservationException;
import sporthub.reservations.api.dto.ErrorResponse;


@Provider
public class InvalidReservationExceptionMapper implements ExceptionMapper<InvalidReservationException> {
    @Override
    public Response toResponse(InvalidReservationException e) {
        ErrorResponse error = new ErrorResponse();
        error.setStatus(404);
        error.setMessage(e.getMessage());
        return Response.status(Response.Status.BAD_REQUEST)
                .type("application/json")
                .entity(error)
                .build();
    }
}