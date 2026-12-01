package com.campusflow.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Données pour créer ou modifier une permission")
public record PermissionRequest(

        @Schema(description = "Nom en MAJUSCULES_AVEC_UNDERSCORES", example = "CLUB_CREATE")
        @NotBlank(message = "name is required")
        @Pattern(regexp = "^[A-Z][A-Z0-9_]{2,59}$", message = "name must be UPPER_SNAKE_CASE (3 to 60 characters)")
        String name,

        @Schema(example = "Créer un club")
        @Size(max = 255)
        String description
) {
}
