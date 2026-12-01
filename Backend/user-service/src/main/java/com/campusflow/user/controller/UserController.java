package com.campusflow.user.controller;

import com.campusflow.user.dto.*;
import com.campusflow.user.entity.RoleName;
import com.campusflow.user.entity.UserStatus;
import com.campusflow.user.security.UserPrincipal;
import com.campusflow.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "Gestion des utilisateurs, profils, rôles et statut des comptes")
public class UserController {

    private static final String ADMIN = "hasRole('ADMIN')";
    private static final String SELF_OR_ADMIN = "hasRole('ADMIN') or @userSecurity.isSelf(#id, authentication)";

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // ---------------------------------------------------------------- utilisateurs

    @GetMapping
    @PreAuthorize(ADMIN)
    @Operation(summary = "List users (admin)", description = "Optional filter by status.")
    @ApiResponse(responseCode = "200", description = "List of users")
    @ApiResponse(responseCode = "403", description = "Admin only",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public List<UserResponse> findAll(
            @Parameter(description = "Filter by account status") @RequestParam(required = false) UserStatus status) {
        return userService.findAll(status);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a user by id",
            description = "Any authenticated caller (also used by other microservices to check identity and account status).")
    @ApiResponse(responseCode = "200", description = "User found")
    @ApiResponse(responseCode = "401", description = "Missing or invalid token",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "User not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public UserResponse findById(@Parameter(description = "User id", example = "1") @PathVariable Long id) {
        return userService.findById(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize(SELF_OR_ADMIN)
    @Operation(summary = "Update the account (email)", description = "The user himself or an admin.")
    @ApiResponse(responseCode = "200", description = "User updated")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Not allowed",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "User not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Email already used",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public UserResponse update(@Parameter(description = "User id", example = "1") @PathVariable Long id,
                               @Valid @RequestBody UserUpdateRequest request) {
        return userService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(ADMIN)
    @Operation(summary = "Delete a user (admin)", description = "Also deletes the profile and the role assignments.")
    @ApiResponse(responseCode = "204", description = "User deleted")
    @ApiResponse(responseCode = "403", description = "Admin only",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "User not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> delete(@Parameter(description = "User id", example = "1") @PathVariable Long id) {
        userService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ---------------------------------------------------------------- profil

    @GetMapping("/{id}/profile")
    @Operation(summary = "Get the profile of a user")
    @ApiResponse(responseCode = "200", description = "Profile found")
    @ApiResponse(responseCode = "404", description = "User or profile not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ProfileResponse getProfile(@Parameter(description = "User id", example = "1") @PathVariable Long id) {
        return userService.getProfile(id);
    }

    @PutMapping("/{id}/profile")
    @PreAuthorize(SELF_OR_ADMIN)
    @Operation(summary = "Update the profile", description = "The user himself or an admin.")
    @ApiResponse(responseCode = "200", description = "Profile updated")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Not allowed",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "User not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Student number already used",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ProfileResponse updateProfile(@Parameter(description = "User id", example = "1") @PathVariable Long id,
                                         @Valid @RequestBody ProfileRequest request) {
        return userService.updateProfile(id, request);
    }

    // ---------------------------------------------------------------- rôles

    @GetMapping("/{id}/roles")
    @Operation(summary = "List the roles (with permissions) of a user",
            description = "Used by other microservices to check roles and permissions.")
    @ApiResponse(responseCode = "200", description = "Roles of the user")
    @ApiResponse(responseCode = "404", description = "User not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public List<RoleResponse> getRoles(@Parameter(description = "User id", example = "1") @PathVariable Long id) {
        return userService.getRoles(id);
    }

    @PostMapping("/{id}/roles")
    @PreAuthorize(ADMIN)
    @Operation(summary = "Assign a role to a user (admin)")
    @ApiResponse(responseCode = "201", description = "Role assigned")
    @ApiResponse(responseCode = "400", description = "Invalid role name",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Admin only",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "User not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "User already has this role",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<UserResponse> assignRole(@Parameter(description = "User id", example = "1") @PathVariable Long id,
                                                   @Valid @RequestBody RoleAssignRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.assignRole(id, request.roleName()));
    }

    @DeleteMapping("/{id}/roles/{roleName}")
    @PreAuthorize(ADMIN)
    @Operation(summary = "Remove a role from a user (admin)")
    @ApiResponse(responseCode = "200", description = "Role removed")
    @ApiResponse(responseCode = "400", description = "Invalid role name",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Admin only, or removing own ADMIN role",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "User not found or role not assigned",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public UserResponse removeRole(@Parameter(description = "User id", example = "1") @PathVariable Long id,
                                   @Parameter(description = "Role name", example = "CLUB_PRESIDENT") @PathVariable RoleName roleName,
                                   @AuthenticationPrincipal UserPrincipal current) {
        return userService.removeRole(id, roleName, current.getId());
    }

    // ---------------------------------------------------------------- statut

    @PatchMapping("/{id}/status")
    @PreAuthorize(ADMIN)
    @Operation(summary = "Activate, deactivate or suspend an account (admin)")
    @ApiResponse(responseCode = "200", description = "Status updated")
    @ApiResponse(responseCode = "400", description = "Invalid status",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Admin only, or own account",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "User not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public UserResponse changeStatus(@Parameter(description = "User id", example = "1") @PathVariable Long id,
                                     @Valid @RequestBody StatusUpdateRequest request,
                                     @AuthenticationPrincipal UserPrincipal current) {
        return userService.changeStatus(id, request.status(), current.getId());
    }
}
