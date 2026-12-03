package com.campusflow.lostfound.dto;

import com.campusflow.lostfound.entity.ItemStatus;
import com.campusflow.lostfound.entity.ItemType;

import java.time.LocalDate;

public record ItemResponse(
        Long id,
        String titre,
        String description,
        String categorie,
        ItemType type,
        String lieu,
        LocalDate dateDeclaration,
        ItemStatus statut,
        Long userId) {
}
