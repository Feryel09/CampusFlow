package com.campusflow.user.controller;

import com.campusflow.user.dto.PermissionRequest;
import com.campusflow.user.dto.PermissionResponse;
import com.campusflow.user.service.PermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/permissions")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Permissions", description = "Gestion des permissions (admin)")
public class PermissionController {

    private final PermissionService permissionService;

    public PermissionController(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @GetMapping
    @Operation(summary = "List permissions")
    @ApiResponse(responseCode = "200", description = "List of permissions")
    public List<PermissionResponse> findAll() {
        return permissionService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a permission by id")
    @ApiResponse(responseCode = "200", description = "Permission found")
    @ApiResponse(responseCode = "404", description = "Permission not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public PermissionResponse findById(@Parameter(description = "Permission id", example = "1") @PathVariable Long id) {
        return permissionService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Create a permission")
    @ApiResponse(responseCode = "201", description = "Permission created")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Permission already exists",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<PermissionResponse> create(@Valid @RequestBody PermissionRequest request) {
        PermissionResponse created = permissionService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a permission")
    @ApiResponse(responseCode = "200", description = "Permission updated")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Permission not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Name already used",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public PermissionResponse update(@Parameter(description = "Permission id", example = "1") @PathVariable Long id,
                                     @Valid @RequestBody PermissionRequest request) {
        return permissionService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a permission", description = "Refused (409) while a role still uses it.")
    @ApiResponse(responseCode = "204", description = "Permission deleted")
    @ApiResponse(responseCode = "404", description = "Permission not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Permission used by a role",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> delete(@Parameter(description = "Permission id", example = "1") @PathVariable Long id) {
        permissionService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
