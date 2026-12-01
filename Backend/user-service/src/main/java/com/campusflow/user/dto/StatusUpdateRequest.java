package com.campusflow.user.dto;

import com.campusflow.user.entity.UserStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Nouveau statut du compte")
public record StatusUpdateRequest(

        @Schema(example = "SUSPENDED")
        @NotNull(message = "status is required")
        UserStatus status
) {
}
