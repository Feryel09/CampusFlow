package tn.esprit.campusflow.clubservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.*;
import tn.esprit.campusflow.clubservice.entity.ClubMemberRole;
import tn.esprit.campusflow.clubservice.entity.ClubMembership;
import tn.esprit.campusflow.clubservice.service.ClubService;
import java.util.List;

@RestController
@RequestMapping("/memberships")
@Tag(name = "Club roles")
public class ClubRoleController {
    private final ClubService clubService;
    public ClubRoleController(ClubService clubService) { this.clubService = clubService; }

    @GetMapping
    @Operation(summary = "Lister toutes les adhésions")
    public List<ClubMembership> all() { return clubService.getAllMemberships(); }

    @PatchMapping("/{id}/role")
    @Operation(summary = "Attribuer un rôle à un membre accepté")
    public ClubMembership assign(@PathVariable Long id, @Valid @RequestBody RoleRequest request) {
        return clubService.assignRole(id, request.role());
    }
    public record RoleRequest(@NotNull ClubMemberRole role) {}
}
