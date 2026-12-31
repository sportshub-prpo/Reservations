package si.sporthub.reservation.api.client;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.WebApplicationException;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import si.sporthub.reservation.api.client.dto.SpaceResponse;
import si.sporthub.reservation.services.gateway.FacilitiesGateway;
import si.sporthub.reservation.services.model.SpaceDetails;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@ApplicationScoped
public class RestFacilitiesGateway implements FacilitiesGateway {
    @Inject
    @RestClient
    FacilitiesClient client;

    @Override
    public Optional<SpaceDetails> findSpace(UUID spaceId) {
        try {
            SpaceResponse response = client.getSpace(spaceId);
            return Optional.of(new SpaceDetails(
                    response.id(),
                    response.facilityId(),
                    response.slotDurationMinutes(),
                    response.openingHours().stream()
                            .map(hours -> new SpaceDetails.OpeningHours(
                                    hours.dayOfWeek(),
                                    hours.openingTime(),
                                    hours.closingTime()
                            ))
                            .collect(Collectors.toSet())
            ));
        } catch (WebApplicationException e) {
            if (e.getResponse().getStatus() == 404) {
                return Optional.empty();
            }
            throw e;
        }
    }
}