package tn.esprit.reservation.reservation.dto;

import java.time.LocalDateTime;

public record RoomAvailabilityResponse(
        Long roomId, LocalDateTime startDateTime, LocalDateTime endDateTime, boolean available
) {
}
