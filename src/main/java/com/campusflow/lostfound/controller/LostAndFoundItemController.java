package com.campusflow.lostfound.controller;

import com.campusflow.lostfound.dto.ClaimResponse;
import com.campusflow.lostfound.dto.CreateClaimRequest;
import com.campusflow.lostfound.dto.CreateItemRequest;
import com.campusflow.lostfound.dto.ItemResponse;
import com.campusflow.lostfound.dto.UpdateItemRequest;
import com.campusflow.lostfound.entity.ItemStatus;
import com.campusflow.lostfound.entity.ItemType;
import com.campusflow.lostfound.service.ClaimService;
import com.campusflow.lostfound.service.LostAndFoundItemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/lost-found/objects")
@Tag(name = "Lost and Found Items", description = "Gestion des annonces d'objets perdus et trouves")
public class LostAndFoundItemController {

    private final LostAndFoundItemService itemService;
    private final ClaimService claimService;

    public LostAndFoundItemController(LostAndFoundItemService itemService, ClaimService claimService) {
        this.itemService = itemService;
        this.claimService = claimService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer une annonce")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Annonce creee"),
            @ApiResponse(responseCode = "400", description = "Donnees invalides")
    })
    public ItemResponse create(@Valid @RequestBody CreateItemRequest request) {
        return itemService.create(request);
    }

    @GetMapping
    @Operation(summary = "Lister et rechercher les annonces")
    @ApiResponse(responseCode = "200", description = "Page d'annonces")
    public Page<ItemResponse> search(
            @RequestParam(required = false) ItemType type,
            @RequestParam(required = false) ItemStatus statut,
            @RequestParam(required = false) String categorie,
            @RequestParam(required = false) String lieu,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long userId,
            @ParameterObject @PageableDefault(size = 20, sort = "dateDeclaration",
                    direction = Sort.Direction.DESC) Pageable pageable) {
        return itemService.search(type, statut, categorie, lieu, q, userId, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une annonce")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Annonce trouvee"),
            @ApiResponse(responseCode = "404", description = "Annonce introuvable")
    })
    public ItemResponse getById(@PathVariable Long id) {
        return itemService.getById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une annonce")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Annonce modifiee"),
            @ApiResponse(responseCode = "403", description = "Action non autorisee"),
            @ApiResponse(responseCode = "404", description = "Annonce introuvable")
    })
    public ItemResponse update(@PathVariable Long id, @Valid @RequestBody UpdateItemRequest request) {
        return itemService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une annonce sans reclamation")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Annonce supprimee"),
            @ApiResponse(responseCode = "404", description = "Annonce introuvable"),
            @ApiResponse(responseCode = "409", description = "Annonce liee a des reclamations")
    })
    public void delete(@PathVariable Long id) {
        itemService.delete(id);
    }

    @PostMapping("/{id}/claims")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Reclamer un objet trouve")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Reclamation creee"),
            @ApiResponse(responseCode = "404", description = "Annonce introuvable"),
            @ApiResponse(responseCode = "409", description = "Reclamation impossible ou en double")
    })
    public ClaimResponse createClaim(@PathVariable Long id, @Valid @RequestBody CreateClaimRequest request) {
        return claimService.create(id, request);
    }
}
