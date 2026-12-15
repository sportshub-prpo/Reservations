package org.acme.persistence.jpa;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.acme.model.Reservation;
import org.acme.persistence.ReservationDao;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class JpaReservationDao implements ReservationDao {

    @Inject
    ReservationRepository repository;

    @Override
    @Transactional
    public Reservation save(Reservation reservation) {
        ReservationEntity entity = ReservationMapper.toEntity(reservation);
        repository.persist(entity);
        reservation.setId(entity.getId());
        return reservation;
    }

    @Override
    public Optional<Reservation> findById(Long id) {
        return repository.findByIdOptional(id)
                .map(ReservationMapper::toDomain);
    }

    @Override
    public List<Reservation> findByUserId(Long userId){
        return repository.list("userId", userId)
                .stream()
                .map(ReservationMapper::toDomain)
                .toList();
    }

    @Override
    public List<Reservation> findBySpaceId(Long spaceId){
        return repository.list("spaceId",spaceId)
                .stream()
                .map(ReservationMapper::toDomain)
                .toList();
    }

    @Override
    public List<Reservation> findByActivityId(Long activityId){
        return repository.list("activityId",activityId)
                .stream()
                .map(ReservationMapper::toDomain)
                .toList();
    }

    @Override
    public List<Reservation> findAll() {
        return repository.listAll()
                .stream()
                .map(ReservationMapper::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public boolean update(Reservation reservation) {
        ReservationEntity entity = repository.findById(reservation.getId());
        if (entity == null) {
            return false;
        }
        ReservationMapper.copyToEntity(reservation, entity);
        return true;
    }
}