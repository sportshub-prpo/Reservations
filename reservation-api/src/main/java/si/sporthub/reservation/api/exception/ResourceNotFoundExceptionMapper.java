package si.sporthub.reservation.api.exception;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import si.sporthub.reservation.services.exception.custom.ResourceNotFoundException;
import sporthub.reservations.api.dto.ErrorResponse;

@Provider
public class ResourceNotFoundExceptionMapper implements ExceptionMapper<ResourceNotFoundException> {
    @Override
    public Response toResponse(ResourceNotFoundException e) {
        ErrorResponse error = new ErrorResponse();
        error.setStatus(404);
        error.setMessage(e.getMessage());
        return Response.status(Response.Status.NOT_FOUND)
                .type("application/json")
                .entity(error)
                .build();
    }
}
