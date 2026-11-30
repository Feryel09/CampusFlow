package tn.esprit.reservation.reservation.dto;

import tn.esprit.reservation.reservation.entity.ReservationStatus;

import java.time.LocalDateTime;

public record ReservationResponse(
        Long id, Long roomId, Long userId, LocalDateTime startDateTime, LocalDateTime endDateTime,
        String purpose, ReservationStatus status
) {
}
