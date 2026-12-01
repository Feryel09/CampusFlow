package com.campusflow.event.dto;

import com.campusflow.event.entity.RegistrationStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Registration returned by the API")
public record RegistrationResponse(

        @Schema(example = "1")
        Long id,

        @Schema(example = "1")
        Long eventId,

        @Schema(example = "10")
        Long studentId,

        @Schema(example = "CONFIRMED")
        RegistrationStatus status,

        @Schema(type = "string", format = "date-time")
        LocalDateTime registeredAt
) {
}
