package si.sporthub.reservation.persistence.persistence.jpa;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.UUID;

@ApplicationScoped
public class ReservationRepository implements PanacheRepositoryBase<ReservationEntity, UUID> {


}