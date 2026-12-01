package com.campusflow.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Permission retournée par l'API")
public record PermissionResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "CLUB_CREATE") String name,
        @Schema(example = "Créer un club") String description
) {
}
