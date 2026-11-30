package tn.esprit.reservation.reservation.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.reservation.reservation.entity.Reservation;

import java.time.LocalDateTime;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select reservation from Reservation reservation where reservation.id = :id")
    Optional<Reservation> findByIdForUpdate(@Param("id") Long id);

    boolean existsByRoom_Id(Long roomId);

    @Query("""
            select count(r) > 0 from Reservation r
            where r.room.id = :roomId
              and r.status in (
                tn.esprit.reservation.reservation.entity.ReservationStatus.PENDING,
                tn.esprit.reservation.reservation.entity.ReservationStatus.CONFIRMED
              )
              and r.startDateTime < :endDateTime and r.endDateTime > :startDateTime
            """)
    boolean existsOverlapping(@Param("roomId") Long roomId,
                              @Param("startDateTime") LocalDateTime startDateTime,
                              @Param("endDateTime") LocalDateTime endDateTime);
}
