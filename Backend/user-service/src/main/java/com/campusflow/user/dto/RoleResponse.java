package com.campusflow.user.dto;

import com.campusflow.user.entity.RoleName;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Rôle et ses permissions")
public record RoleResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "STUDENT") RoleName name,
        @Schema(example = "Étudiant") String description,
        @Schema(example = "[\"CLUB_JOIN\", \"EVENT_REGISTER\"]") List<String> permissions
) {
}
