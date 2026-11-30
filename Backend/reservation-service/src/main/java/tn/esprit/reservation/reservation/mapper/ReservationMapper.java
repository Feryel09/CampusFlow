package tn.esprit.reservation.reservation.mapper;

import tn.esprit.reservation.reservation.dto.ReservationRequest;
import tn.esprit.reservation.reservation.dto.ReservationResponse;
import tn.esprit.reservation.reservation.dto.RoomRequest;
import tn.esprit.reservation.reservation.dto.RoomResponse;
import tn.esprit.reservation.reservation.entity.Reservation;
import tn.esprit.reservation.reservation.entity.Room;

public final class ReservationMapper {

    private ReservationMapper() {
    }

    public static Room toEntity(RoomRequest request) {
        Room room = new Room(request.name(), request.building(), request.capacity(), request.roomType());
        if (request.status() != null) {
            room.setStatus(request.status());
        }
        return room;
    }

    public static void updateEntity(Room room, RoomRequest request) {
        room.updateDetails(request.name(), request.building(), request.capacity(), request.roomType());
        if (request.status() != null) {
            room.setStatus(request.status());
        }
    }

    public static RoomResponse toResponse(Room room) {
        return new RoomResponse(room.getId(), room.getName(), room.getBuilding(), room.getCapacity(),
                room.getRoomType(), room.getStatus());
    }

    public static Reservation toEntity(Room room, ReservationRequest request) {
        return new Reservation(room, request.userId(), request.startDateTime(), request.endDateTime(),
                request.purpose());
    }

    public static ReservationResponse toResponse(Reservation reservation) {
        return new ReservationResponse(reservation.getId(), reservation.getRoom().getId(), reservation.getUserId(),
                reservation.getStartDateTime(), reservation.getEndDateTime(), reservation.getPurpose(),
                reservation.getStatus());
    }
}
