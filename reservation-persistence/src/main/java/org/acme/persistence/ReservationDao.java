package org.acme.persistence;
import org.acme.model.Reservation;
import java.util.List;
import java.util.Optional;

public interface ReservationDao {

    Reservation save(Reservation reservation);

    Optional<Reservation> findById(Long id);

    List<Reservation> findAll();

    boolean update(Reservation reservation);

    List<Reservation> findByUserId(Long userId);

    List<Reservation> findBySpaceId(Long spaceId);

    List<Reservation> findByActivityId(Long activityId);
}