package com.campusflow.lostfound.dto;

import com.campusflow.lostfound.entity.ItemType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateItemRequest(
        @NotBlank @Size(max = 150) String titre,
        @NotBlank @Size(max = 2000) String description,
        @NotBlank @Size(max = 80) String categorie,
        @NotNull ItemType type,
        @NotBlank @Size(max = 150) String lieu) {
}
