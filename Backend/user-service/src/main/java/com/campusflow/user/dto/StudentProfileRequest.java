package com.campusflow.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Informations universitaires d'un étudiant")
public record StudentProfileRequest(

        @Schema(description = "Numéro d'étudiant (unique)", example = "21IT0457")
        @NotBlank(message = "studentNumber is required")
        @Size(max = 30)
        String studentNumber,

        @Schema(description = "Filière", example = "Génie logiciel")
        @NotBlank(message = "major is required")
        @Size(max = 100)
        String major,

        @Schema(description = "Niveau d'études", example = "3ème année")
        @NotBlank(message = "studyLevel is required")
        @Size(max = 30)
        String studyLevel
) {
}
