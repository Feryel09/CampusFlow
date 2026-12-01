package com.campusflow.user.dto;

import com.campusflow.user.entity.RoleName;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

@Schema(description = "Données pour créer un rôle")
public record RoleRequest(

        @Schema(example = "CLUB_PRESIDENT")
        @NotNull(message = "name is required")
        RoleName name,

        @Schema(example = "Président de club")
        @Size(max = 255)
        String description,

        @Schema(description = "Noms des permissions à associer", example = "[\"CLUB_CREATE\"]")
        Set<String> permissions
) {
}
