package tn.esprit.reservation.reservation.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import tn.esprit.reservation.reservation.entity.PendingReservationEvent;

import java.util.Optional;

public interface PendingReservationEventRepository extends JpaRepository<PendingReservationEvent, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PendingReservationEvent> findFirstByOrderByIdAsc();
}
