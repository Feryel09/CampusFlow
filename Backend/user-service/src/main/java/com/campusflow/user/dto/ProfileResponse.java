package com.campusflow.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Profil retourné par l'API")
public record ProfileResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Rana") String firstName,
        @Schema(example = "Ben Atig") String lastName,
        @Schema(example = "+21620123456", nullable = true) String phone,
        @Schema(nullable = true) String bio,
        @Schema(nullable = true) String avatarUrl,
        @Schema(nullable = true) StudentProfileResponse studentProfile
) {
}
