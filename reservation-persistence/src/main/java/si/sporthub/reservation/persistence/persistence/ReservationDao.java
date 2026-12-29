package si.sporthub.reservation.persistence.persistence;
import si.sporthub.reservation.persistence.model.Reservation;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReservationDao {

    Reservation save(Reservation reservation);

    Optional<Reservation> findById(UUID id);

    List<Reservation> findAll();

    boolean update(Reservation reservation);

    List<Reservation> findByUserId(UUID userId);

    List<Reservation> findBySpaceId(UUID spaceId);

    List<Reservation> findByActivityId(UUID activityId);
}