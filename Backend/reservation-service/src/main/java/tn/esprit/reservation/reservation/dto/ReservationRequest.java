package tn.esprit.reservation.reservation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record ReservationRequest(
        @NotNull @Positive @Schema(example = "1") Long roomId,
        @NotNull @Positive @Schema(example = "42") Long userId,
        @NotNull @Schema(example = "2027-06-10T09:00:00", format = "local-date-time") LocalDateTime startDateTime,
        @NotNull @Schema(example = "2027-06-10T10:00:00", format = "local-date-time") LocalDateTime endDateTime,
        @NotBlank @Size(max = 500) @Schema(example = "Club meeting") String purpose
) {
}
