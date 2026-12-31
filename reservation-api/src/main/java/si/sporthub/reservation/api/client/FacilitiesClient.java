package si.sporthub.reservation.api.client;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;
import si.sporthub.reservation.api.client.dto.SpaceResponse;
import java.util.UUID;

@Path("/spaces")
@Produces(MediaType.APPLICATION_JSON)
@RegisterRestClient(configKey = "facilities")
public interface FacilitiesClient {

    @GET
    @Path("/{spaceId}")
    SpaceResponse getSpace(@PathParam("spaceId") UUID spaceId);
}