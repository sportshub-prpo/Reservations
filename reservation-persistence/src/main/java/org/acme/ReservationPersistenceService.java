package org.acme;
import jakarta.enterprise.context.ApplicationScoped;
import org.acme.model.Reservation;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@ApplicationScoped
public class ReservationPersistenceService {

    private final Map<Long, Reservation> reservations = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    public Reservation save(Reservation reservation) {
        reservation.setId(nextId.getAndIncrement());
        reservations.put(reservation.getId(), reservation);
        return reservation;
    }

    public Optional<Reservation> findById(Long id) {
        return Optional.ofNullable(reservations.get(id));
    }

    public List<Reservation> findAll() {
        return List.copyOf(reservations.values());
    }

    public boolean update(Reservation reservation) {
        return reservations.replace(reservation.getId(), reservation) != null;
    }
}