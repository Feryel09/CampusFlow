package tn.esprit.reservation.reservation.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "reservation_event_outbox", uniqueConstraints = {
        @UniqueConstraint(name = "uk_reservation_event_id", columnNames = "event_id")
})
public class PendingReservationEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 36)
    private String eventId;

    @Column(nullable = false, length = 40)
    private String routingKey;

    @Column(nullable = false, length = 2000)
    private String payload;

    protected PendingReservationEvent() {
    }

    public PendingReservationEvent(String eventId, String routingKey, String payload) {
        this.eventId = eventId;
        this.routingKey = routingKey;
        this.payload = payload;
    }

    public String getEventId() {
        return eventId;
    }

    public String getRoutingKey() {
        return routingKey;
    }

    public String getPayload() {
        return payload;
    }
}
