package si.sporthub.reservation.api.mapper;

import sporthub.reservations.api.dto.ActivityReservationRequest;
import sporthub.reservations.api.dto.ReservationRequest;
import sporthub.reservations.api.dto.SpaceReservationRequest;
import sporthub.reservations.api.dto.UpdateReservationRequest;
import si.sporthub.reservation.persistence.model.Reservation;
import si.sporthub.reservation.persistence.model.ReservationType;
import si.sporthub.reservation.persistence.model.ReservationStatus;

public class ReservationMapper {

    public static Reservation toModel(ReservationRequest request) {
        Reservation reservation = new Reservation();

        if (request instanceof SpaceReservationRequest space) {
            reservation.setType(ReservationType.SPACE);
            reservation.setSpaceId(space.getSpaceId());
            reservation.setStartAt(space.getStartAt());
            reservation.setEndAt(space.getEndAt());
        } else if (request instanceof ActivityReservationRequest activity) {
            reservation.setType(ReservationType.ACTIVITY);
            reservation.setActivityId(activity.getActivityId());
        } else {
            return null;
        }

        return reservation;
    }

    public static Reservation toModel(UpdateReservationRequest request) {

        if (request == null) {
            return null;
        }

        Reservation reservation = new Reservation();
        reservation.setStartAt(request.getStartAt());
        reservation.setEndAt(request.getEndAt());
        return reservation;
    }

    public static ReservationType toModel(sporthub.reservations.api.dto.ReservationType type) {
        return type == null ? null : ReservationType.valueOf(type.name());
    }

    public static ReservationStatus toModel(sporthub.reservations.api.dto.ReservationStatus status) {
        return status == null ? null : ReservationStatus.valueOf(status.name());
    }

    public static sporthub.reservations.api.dto.Reservation toDto(Reservation reservation) {
        return new sporthub.reservations.api.dto.Reservation()
                .id(reservation.getId())
                .userId(reservation.getUserId())
                .spaceId(reservation.getSpaceId())
                .activityId(reservation.getActivityId())
                .type(sporthub.reservations.api.dto.ReservationType.valueOf(reservation.getType().name()))
                .status(sporthub.reservations.api.dto.ReservationStatus.valueOf(reservation.getStatus().name()))
                .startAt(reservation.getStartAt())
                .endAt(reservation.getEndAt())
                .createdAt(reservation.getCreatedAt());
    }
}