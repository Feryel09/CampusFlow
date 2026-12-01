package com.campusflow.event.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

@Schema(description = "Data used to create or update an event (the status is changed with /publish and /cancel)")
public record EventRequest(

        @Schema(description = "Event title", example = "Spring Boot Workshop")
        @NotBlank(message = "title is required")
        @Size(max = 150, message = "title must be at most 150 characters")
        String title,

        @Schema(description = "Event description", example = "Build a microservice step by step")
        @Size(max = 2000, message = "description must be at most 2000 characters")
        String description,

        @Schema(description = "Where the event takes place", example = "Amphi A")
        @NotBlank(message = "location is required")
        @Size(max = 200, message = "location must be at most 200 characters")
        String location,

        @Schema(description = "Start date and time", example = "2026-12-10T14:00:00", type = "string", format = "date-time")
        @NotNull(message = "startDate is required")
        LocalDateTime startDate,

        @Schema(description = "End date and time (after startDate)", example = "2026-12-10T17:00:00", type = "string", format = "date-time")
        @NotNull(message = "endDate is required")
        LocalDateTime endDate,

        @Schema(description = "Maximum number of participants", example = "50")
        @NotNull(message = "capacity is required")
        @Min(value = 1, message = "capacity must be at least 1")
        Integer capacity,

        @Schema(description = "Id of the organizer (user of the User Service)", example = "1")
        @NotNull(message = "organizerId is required")
        @Positive(message = "organizerId must be positive")
        Long organizerId,

        @Schema(description = "Id of the event category", example = "1")
        @NotNull(message = "categoryId is required")
        Long categoryId
) {
}
