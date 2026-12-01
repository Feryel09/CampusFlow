package com.campusflow.user.dto;

import com.campusflow.user.entity.UserStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@Schema(description = "Utilisateur retourné par l'API (le mot de passe n'est jamais exposé)")
public record UserResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "rana@campusflow.tn") String email,
        @Schema(example = "ACTIVE") UserStatus status,
        @Schema(description = "Noms des rôles", example = "[\"STUDENT\"]") List<String> roles,
        ProfileResponse profile,
        Instant createdAt,
        Instant updatedAt
) {
}
