package si.sporthub.reservation.api.exception;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import si.sporthub.reservation.services.exception.custom.ReservationConflictException;
import sporthub.reservations.api.dto.ErrorResponse;

@Provider
public class ReservationConflictExceptionMapper implements ExceptionMapper<ReservationConflictException> {
    @Override
    public Response toResponse(ReservationConflictException e){
        ErrorResponse error = new ErrorResponse();
        error.setStatus(409);
        error.setMessage(e.getMessage());
        return Response.status(Response.Status.CONFLICT)
                .type("application/json")
                .entity(error)
                .build();
    }
}
