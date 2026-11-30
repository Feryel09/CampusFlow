package tn.esprit.reservation.reservation.event;

import tn.esprit.reservation.reservation.entity.ReservationStatus;

public enum ReservationEventType {
    REQUESTED("ReservationRequested", ReservationStatus.PENDING),
    CONFIRMED("ReservationConfirmed", ReservationStatus.CONFIRMED),
    REJECTED("ReservationRejected", ReservationStatus.REJECTED),
    CANCELLED("ReservationCancelled", ReservationStatus.CANCELLED);

    private final String routingKey;
    private final ReservationStatus status;

    ReservationEventType(String routingKey, ReservationStatus status) {
        this.routingKey = routingKey;
        this.status = status;
    }

    public String routingKey() {
        return routingKey;
    }

    public ReservationStatus status() {
        return status;
    }
}
