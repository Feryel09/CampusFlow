package tn.esprit.campusflow.clubservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;
import tn.esprit.campusflow.clubservice.entity.ClubMembership;
import tn.esprit.campusflow.clubservice.service.ClubService;

@RestController
@RequestMapping("/memberships")
@Tag(name = "Club memberships", description = "Acceptation, refus et annulation des adhésions")
public class MembershipController {
    private final ClubService clubService;

    public MembershipController(ClubService clubService) { this.clubService = clubService; }

    @PutMapping("/{id}/accept")
    @Operation(summary = "Accepter une demande d'adhésion")
    public ClubMembership accept(@PathVariable Long id) {
        return clubService.acceptMembership(id);
    }

    @PutMapping("/{id}/reject")
    @Operation(summary = "Refuser une demande d'adhésion")
    public ClubMembership reject(@PathVariable Long id) {
        return clubService.rejectMembership(id);
    }

    @PutMapping("/{id}/cancel")
    @Operation(summary = "Annuler une adhésion")
    public ClubMembership cancel(@PathVariable Long id) {
        return clubService.cancelMembership(id);
    }
}
