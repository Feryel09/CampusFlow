package tn.esprit.reservation.reservation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tn.esprit.reservation.reservation.entity.RoomStatus;

public record RoomRequest(
        @NotBlank @Size(max = 100) @Schema(example = "A101") String name,
        @NotBlank @Size(max = 100) @Schema(example = "Building A") String building,
        @NotNull @Positive @Schema(example = "30") Integer capacity,
        @NotBlank @Size(max = 60) @Schema(example = "Classroom") String roomType,
        @Schema(description = "Defaults to AVAILABLE on create. Omit to keep the current status on update.")
        RoomStatus status
) {
}
