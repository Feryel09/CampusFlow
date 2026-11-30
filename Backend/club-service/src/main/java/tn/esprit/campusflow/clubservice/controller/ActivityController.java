package tn.esprit.campusflow.clubservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.campusflow.clubservice.entity.ActivityParticipation;
import tn.esprit.campusflow.clubservice.entity.ParticipationStatus;
import tn.esprit.campusflow.clubservice.service.ClubService;
import java.util.List;

@RestController
@RequestMapping("/activities")
@Tag(name = "Activity participation")
public class ActivityController {
    private final ClubService clubService;
    public ActivityController(ClubService clubService) { this.clubService = clubService; }

    @PostMapping("/{id}/participants")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Inscrire un étudiant à une activité")
    public ActivityParticipation register(@PathVariable Long id, @Valid @RequestBody ParticipantRequest request) {
        return clubService.registerForActivity(id, request.studentId());
    }

    @GetMapping("/{id}/participants")
    public List<ActivityParticipation> participants(@PathVariable Long id) {
        return clubService.getActivityParticipants(id);
    }

    @PatchMapping("/participations/{participationId}/status")
    public ActivityParticipation updateStatus(@PathVariable Long participationId, @Valid @RequestBody StatusRequest request) {
        return clubService.updateParticipationStatus(participationId, request.status());
    }

    public record ParticipantRequest(@NotNull Long studentId) {}
    public record StatusRequest(@NotNull ParticipationStatus status) {}
}
