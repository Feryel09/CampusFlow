package com.campusflow.event.dto;

import com.campusflow.event.entity.EventStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Event returned by the API")
public record EventResponse(

        @Schema(example = "1")
        Long id,

        @Schema(example = "Spring Boot Workshop")
        String title,

        @Schema(example = "Build a microservice step by step")
        String description,

        @Schema(example = "Amphi A")
        String location,

        @Schema(example = "2026-12-10T14:00:00", type = "string", format = "date-time")
        LocalDateTime startDate,

        @Schema(example = "2026-12-10T17:00:00", type = "string", format = "date-time")
        LocalDateTime endDate,

        @Schema(example = "50")
        int capacity,

        @Schema(description = "Number of confirmed registrations", example = "12")
        int registeredCount,

        @Schema(description = "Remaining seats (capacity - registeredCount)", example = "38")
        int availableSeats,

        @Schema(example = "PUBLISHED")
        EventStatus status,

        @Schema(example = "1")
        Long organizerId,

        @Schema(type = "string", format = "date-time")
        LocalDateTime createdAt,

        EventCategoryResponse category
) {
}
