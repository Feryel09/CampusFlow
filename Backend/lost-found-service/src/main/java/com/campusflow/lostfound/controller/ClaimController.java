package com.campusflow.lostfound.controller;

import com.campusflow.lostfound.dto.ClaimResponse;
import com.campusflow.lostfound.service.ClaimService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/lost-found/claims")
@Tag(name = "Claims", description = "Traitement des demandes de recuperation")
public class ClaimController {

    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    @PutMapping("/{id}/accept")
    @Operation(summary = "Accepter une reclamation")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reclamation acceptee"),
            @ApiResponse(responseCode = "403", description = "Action non autorisee"),
            @ApiResponse(responseCode = "404", description = "Reclamation introuvable"),
            @ApiResponse(responseCode = "409", description = "Transition d'etat impossible")
    })
    public ClaimResponse accept(@PathVariable Long id) {
        return claimService.accept(id);
    }

    @PutMapping("/{id}/reject")
    @Operation(summary = "Refuser une reclamation")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reclamation refusee"),
            @ApiResponse(responseCode = "403", description = "Action non autorisee"),
            @ApiResponse(responseCode = "404", description = "Reclamation introuvable"),
            @ApiResponse(responseCode = "409", description = "Transition d'etat impossible")
    })
    public ClaimResponse reject(@PathVariable Long id) {
        return claimService.reject(id);
    }
}
