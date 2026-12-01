package com.campusflow.user.dto;

import com.campusflow.user.entity.RoleName;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Rôle à attribuer à un utilisateur")
public record RoleAssignRequest(

        @Schema(example = "CLUB_PRESIDENT")
        @NotNull(message = "roleName is required")
        RoleName roleName
) {
}
