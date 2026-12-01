package com.campusflow.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Informations universitaires retournées par l'API")
public record StudentProfileResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "21IT0457") String studentNumber,
        @Schema(example = "Génie logiciel") String major,
        @Schema(example = "3ème année") String studyLevel
) {
}
