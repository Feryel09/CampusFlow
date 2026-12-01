package com.campusflow.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.util.Set;

@Schema(description = "Données pour modifier un rôle (le nom d'un rôle ne change pas)")
public record RoleUpdateRequest(

        @Schema(example = "Président de club")
        @Size(max = 255)
        String description,

        @Schema(description = "Liste COMPLÈTE des permissions du rôle (remplace l'ancienne). Si absente, elle est conservée.",
                example = "[\"CLUB_CREATE\", \"CLUB_MEMBERSHIP_MANAGE\"]", nullable = true)
        Set<String> permissions
) {
}
