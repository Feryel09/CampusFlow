package com.campusflow.event.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "Data used to register a student to an event")
public record RegistrationRequest(

        @Schema(description = "Id of the student (user of the User Service)", example = "10")
        @NotNull(message = "studentId is required")
        @Positive(message = "studentId must be positive")
        Long studentId
) {
}
