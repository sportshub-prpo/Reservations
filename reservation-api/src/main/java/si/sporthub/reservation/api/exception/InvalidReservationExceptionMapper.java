package si.sporthub.reservation.api.exception;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import si.sporthub.reservation.services.exception.custom.InvalidReservationException;
import sporthub.reservations.api.dto.ErrorResponse;


@Provider
public class InvalidReservationExceptionMapper implements ExceptionMapper<InvalidReservationException> {
    @Override
    public Response toResponse(InvalidReservationException e) {
        ErrorResponse error = new ErrorResponse();
        error.setStatus(400);
        error.setMessage(e.getMessage());
        return Response.status(Response.Status.BAD_REQUEST)
                .type("application/json")
                .entity(error)
                .build();
    }
}