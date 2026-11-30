package tn.esprit.reservation.reservation.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.reservation.reservation.entity.PendingReservationEvent;
import tn.esprit.reservation.reservation.entity.Reservation;
import tn.esprit.reservation.reservation.repository.PendingReservationEventRepository;

@Component
public class ReservationEventOutbox {

    private final PendingReservationEventRepository repository;
    private final ObjectMapper objectMapper;

    public ReservationEventOutbox(PendingReservationEventRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(Reservation reservation, ReservationEventType type) {
        ReservationEvent event = ReservationEvent.from(reservation, type);
        try {
            repository.save(new PendingReservationEvent(event.eventId().toString(), event.eventType(),
                    objectMapper.writeValueAsString(event)));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not serialize reservation event", ex);
        }
    }
}
