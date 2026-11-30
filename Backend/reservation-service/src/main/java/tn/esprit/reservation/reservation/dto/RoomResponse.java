package tn.esprit.reservation.reservation.dto;

import tn.esprit.reservation.reservation.entity.RoomStatus;

public record RoomResponse(Long id, String name, String building, Integer capacity, String roomType, RoomStatus status) {
}
