package si.sporthub.reservation.services;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import si.sporthub.reservation.services.exception.custom.ResourceNotFoundException;
import si.sporthub.reservation.services.gateway.FacilitiesGateway;
import si.sporthub.reservation.services.model.SpaceDetails;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class SpaceService {

    @Inject
    FacilitiesGateway facilitiesGateway;

    public SpaceDetails getSpace(UUID spaceId) {
        return facilitiesGateway.findSpace(spaceId)
                .orElseThrow(() -> new ResourceNotFoundException("Space not found"));
    }
    public Optional<SpaceDetails.OpeningHours> getOpeningHours(SpaceDetails space, LocalDate date) {
        return space.openingHours().stream()
                .filter(hours -> hours.dayOfWeek() == date.getDayOfWeek())
                .findFirst();
    }

}
