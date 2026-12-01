package com.campusflow.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Données modifiables du compte (le profil se modifie via /profile)")
public record UserUpdateRequest(

        @Schema(description = "Nouvelle adresse e-mail (unique)", example = "rana.benatig@campusflow.tn")
        @NotBlank(message = "email is required")
        @Email(message = "email must be a valid email address")
        @Size(max = 150)
        String email
) {
}
