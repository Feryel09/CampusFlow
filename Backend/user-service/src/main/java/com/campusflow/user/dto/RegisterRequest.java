package com.campusflow.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Données d'inscription. Le rôle STUDENT est attribué automatiquement.")
public record RegisterRequest(

        @Schema(description = "Adresse e-mail (unique)", example = "rana@campusflow.tn")
        @NotBlank(message = "email is required")
        @Email(message = "email must be a valid email address")
        @Size(max = 150)
        String email,

        @Schema(description = "Mot de passe : 8 à 72 caractères avec au moins une lettre et un chiffre", example = "Student123")
        @NotBlank(message = "password is required")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,72}$",
                message = "password must be 8 to 72 characters with at least one letter and one digit")
        String password,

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

        @Schema(description = "Informations étudiant (optionnel)", nullable = true)
        @Valid
        StudentProfileRequest studentProfile
) {
}
