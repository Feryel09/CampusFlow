package com.campusflow.event.controller;

import com.campusflow.event.dto.RegistrationRequest;
import com.campusflow.event.dto.RegistrationResponse;
import com.campusflow.event.service.RegistrationService;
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
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Registrations", description = "Register students to events")
public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping("/events/{eventId}/registrations")
    @Operation(summary = "Register a student to an event")
    @ApiResponse(responseCode = "201", description = "Registration created")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Event not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Event not published, over, full, or student already registered",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<RegistrationResponse> register(
            @Parameter(description = "Event id", example = "1") @PathVariable Long eventId,
            @Valid @RequestBody RegistrationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(registrationService.register(eventId, request));
    }

    @GetMapping("/events/{eventId}/registrations")
    @Operation(summary = "List the participants of an event")
    @ApiResponse(responseCode = "200", description = "Registrations of the event")
    @ApiResponse(responseCode = "404", description = "Event not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public List<RegistrationResponse> findByEvent(
            @Parameter(description = "Event id", example = "1") @PathVariable Long eventId) {
        return registrationService.findByEvent(eventId);
    }

    @DeleteMapping("/registrations/{id}")
    @Operation(summary = "Cancel a registration", description = "Frees a seat of the event.")
    @ApiResponse(responseCode = "204", description = "Registration deleted")
    @ApiResponse(responseCode = "404", description = "Registration not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> delete(@Parameter(description = "Registration id", example = "1") @PathVariable Long id) {
        registrationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
