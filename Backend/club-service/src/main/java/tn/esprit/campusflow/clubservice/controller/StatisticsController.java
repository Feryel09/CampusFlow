package tn.esprit.campusflow.clubservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;
import tn.esprit.campusflow.clubservice.dto.ClubStatistics;
import tn.esprit.campusflow.clubservice.service.ClubService;

@RestController
@RequestMapping("/clubs")
@Tag(name = "Club statistics")
public class StatisticsController {
    private final ClubService clubService;
    public StatisticsController(ClubService clubService) { this.clubService = clubService; }

    @GetMapping("/{id}/statistics")
    @Operation(summary = "Consulter les statistiques d'un club")
    public ClubStatistics statistics(@PathVariable Long id) { return clubService.getStatistics(id); }
}
