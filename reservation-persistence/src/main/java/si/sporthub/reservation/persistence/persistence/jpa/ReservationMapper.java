package si.sporthub.reservation.persistence.persistence.jpa;
import si.sporthub.reservation.persistence.model.Reservation;
public class ReservationMapper {
    public static ReservationEntity toEntity(Reservation reservation) {
        ReservationEntity entity = new ReservationEntity();
        copyToEntity(reservation, entity);
        return entity;
    }
    public static Reservation toDomain(ReservationEntity entity) {
        Reservation reservation = new Reservation();
        reservation.setId(entity.getId());
        reservation.setUserId(entity.getUserId());
        reservation.setSpaceId(entity.getSpaceId());
        reservation.setActivityId(entity.getActivityId());
        reservation.setType(entity.getType());
        reservation.setStatus(entity.getStatus());
        reservation.setStartAt(entity.getStartAt());
        reservation.setEndAt(entity.getEndAt());
        reservation.setCreatedAt(entity.getCreatedAt());
        return reservation;
    }
    public static void copyToEntity(Reservation reservation, ReservationEntity entity) {
        entity.setUserId(reservation.getUserId());
        entity.setSpaceId(reservation.getSpaceId());
        entity.setActivityId(reservation.getActivityId());
        entity.setType(reservation.getType());
        entity.setStatus(reservation.getStatus());
        entity.setStartAt(reservation.getStartAt());
        entity.setEndAt(reservation.getEndAt());
        entity.setCreatedAt(reservation.getCreatedAt());
    }
}