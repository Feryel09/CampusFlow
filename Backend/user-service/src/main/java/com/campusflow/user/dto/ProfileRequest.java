package com.campusflow.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Données pour modifier un profil. Si studentProfile est absent, il est conservé tel quel.")
public record ProfileRequest(

        @Schema(description = "Prénom", example = "Rana")
        @NotBlank(message = "firstName is required")
        @Size(max = 50)
        String firstName,

        @Schema(description = "Nom", example = "Ben Atig")
        @NotBlank(message = "lastName is required")
        @Size(max = 50)
        String lastName,

        @Schema(description = "Téléphone (optionnel)", example = "+21620123456", nullable = true)
        @Pattern(regexp = "^\\+?[0-9 ]{8,15}$", message = "phone must contain 8 to 15 digits (optional leading +)")
        String phone,

        @Schema(description = "Courte biographie (optionnel)", nullable = true)
        @Size(max = 500)
        String bio,

        @Schema(description = "URL de la photo de profil (optionnel)", nullable = true)
        @Size(max = 255)
        String avatarUrl,

        @Schema(description = "Informations étudiant (optionnel)", nullable = true)
        @Valid
        StudentProfileRequest studentProfile
) {
}
