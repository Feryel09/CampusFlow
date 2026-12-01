package com.campusflow.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Réponse de connexion : token JWT + utilisateur")
public record AuthResponse(

        @Schema(description = "Token JWT à envoyer dans l'en-tête Authorization: Bearer <token>")
        String accessToken,

        @Schema(example = "Bearer")
        String tokenType,

        @Schema(description = "Durée de validité du token en secondes", example = "3600")
        long expiresIn,

        UserResponse user
) {
}
