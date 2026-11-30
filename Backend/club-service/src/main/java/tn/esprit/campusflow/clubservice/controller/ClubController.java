package tn.esprit.campusflow.clubservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.campusflow.clubservice.entity.Club;
import tn.esprit.campusflow.clubservice.entity.ClubActivity;
import tn.esprit.campusflow.clubservice.entity.ClubMembership;
import tn.esprit.campusflow.clubservice.service.ClubService;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/clubs")
@Tag(name = "Clubs", description = "Gestion des clubs CampusFlow")
public class ClubController {
    private final ClubService clubService;

    public ClubController(ClubService clubService) { this.clubService = clubService; }

    @GetMapping
    @Operation(summary = "Lister les clubs")
    public List<Club> getAll() { return clubService.getAllClubs(); }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un club")
    public Club getById(@PathVariable Long id) { return clubService.getClub(id); }

    @PostMapping
    @Operation(summary = "Créer un club")
    public ResponseEntity<Club> create(@Valid @RequestBody Club club) {
        Club created = clubService.createClub(club);
        return ResponseEntity.created(URI.create("/clubs/" + created.getId())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un club")
    public Club update(@PathVariable Long id, @Valid @RequestBody Club club) {
        return clubService.updateClub(id, club);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un club")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        clubService.deleteClub(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/memberships")
    @Operation(summary = "Lister les adhésions d'un club")
    public List<ClubMembership> memberships(@PathVariable Long id) {
        return clubService.getMemberships(id);
    }

    @PostMapping("/{id}/memberships")
    @Operation(summary = "Demander à rejoindre un club")
    public ResponseEntity<ClubMembership> requestMembership(
            @PathVariable Long id, @Valid @RequestBody MembershipRequest request) {
        ClubMembership created = clubService.requestMembership(id, request.studentId());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/{id}/activities")
    @Operation(summary = "Créer une activité pour un club")
    public ResponseEntity<ClubActivity> createActivity(
            @PathVariable Long id, @Valid @RequestBody ClubActivity activity) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clubService.createActivity(id, activity));
    }

    @GetMapping("/{id}/activities")
    @Operation(summary = "Lister les activités d'un club")
    public List<ClubActivity> activities(@PathVariable Long id) {
        return clubService.getActivities(id);
    }

    public record MembershipRequest(@jakarta.validation.constraints.NotNull Long studentId) {}
}
