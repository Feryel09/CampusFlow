package com.campusflow.lostfound.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateClaimRequest(@NotBlank @Size(max = 2000) String message) {
}
