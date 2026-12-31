package si.sporthub.reservation.services.gateway;
import si.sporthub.reservation.services.model.SpaceDetails;
import java.util.Optional;
import java.util.UUID;
public interface FacilitiesGateway {
    Optional<SpaceDetails> findSpace(UUID spaceId);
}