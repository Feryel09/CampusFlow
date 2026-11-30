package tn.esprit.reservation.reservation.event;

import tn.esprit.reservation.reservation.entity.Reservation;

import java.time.Instant;
import java.util.UUID;

public record ReservationEvent(UUID eventId, String eventType, Instant occurredAt, String producer, Data data) {

    public record Data(Long reservationId, Long userId, Long roomId) {
    }

    public static ReservationEvent from(Reservation reservation, ReservationEventType type) {
        Data data = new Data(reservation.getId(), reservation.getUserId(), reservation.getRoom().getId());
        return new ReservationEvent(UUID.randomUUID(), type.routingKey(), Instant.now(), "reservation-service", data);
    }
}
