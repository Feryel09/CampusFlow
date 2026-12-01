package com.campusflow.event.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Event category returned by the API")
public record EventCategoryResponse(

        @Schema(example = "1")
        Long id,

        @Schema(example = "Workshop")
        String name,

        @Schema(example = "Hands-on technical workshops")
        String description
) {
}
