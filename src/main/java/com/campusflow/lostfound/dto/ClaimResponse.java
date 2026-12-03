package com.campusflow.lostfound.dto;

import com.campusflow.lostfound.entity.ClaimStatus;

import java.time.LocalDateTime;

public record ClaimResponse(
        Long id,
        Long objetId,
        Long userId,
        String message,
        LocalDateTime dateReclamation,
        ClaimStatus statut) {
}
