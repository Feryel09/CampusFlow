package com.campusflow.event.controller;

import com.campusflow.event.dto.EventRequest;
import com.campusflow.event.dto.EventResponse;
import com.campusflow.event.entity.EventStatus;
import com.campusflow.event.service.EventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/events")
@Tag(name = "Events", description = "Manage campus events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    @Operation(summary = "List events", description = "Both filters are optional; soonest events first.")
    @ApiResponse(responseCode = "200", description = "List of events")
    @ApiResponse(responseCode = "404", description = "Category not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public List<EventResponse> findAll(
            @Parameter(description = "Only events with this status") @RequestParam(required = false) EventStatus status,
            @Parameter(description = "Only events of this category") @RequestParam(required = false) Long categoryId) {
        return eventService.search(status, categoryId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an event by id")
    @ApiResponse(responseCode = "200", description = "Event found")
    @ApiResponse(responseCode = "404", description = "Event not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public EventResponse findById(@Parameter(description = "Event id", example = "1") @PathVariable Long id) {
        return eventService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Create an event", description = "The event is created with the status DRAFT.")
    @ApiResponse(responseCode = "201", description = "Event created")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Category not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<EventResponse> create(@Valid @RequestBody EventRequest request) {
        EventResponse created = eventService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an event", description = "A cancelled event cannot be modified.")
    @ApiResponse(responseCode = "200", description = "Event updated")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Event or category not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Event cancelled or capacity below registrations",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public EventResponse update(@Parameter(description = "Event id", example = "1") @PathVariable Long id,
                                @Valid @RequestBody EventRequest request) {
        return eventService.update(id, request);
    }

    @PutMapping("/{id}/publish")
    @Operation(summary = "Publish an event", description = "DRAFT -> PUBLISHED. Registrations are then open.")
    @ApiResponse(responseCode = "200", description = "Event published")
    @ApiResponse(responseCode = "404", description = "Event not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Event is not a DRAFT",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public EventResponse publish(@Parameter(description = "Event id", example = "1") @PathVariable Long id) {
        return eventService.publish(id);
    }

    @PutMapping("/{id}/cancel")
    @Operation(summary = "Cancel an event", description = "Also cancels all its confirmed registrations.")
    @ApiResponse(responseCode = "200", description = "Event cancelled")
    @ApiResponse(responseCode = "404", description = "Event not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Event already cancelled",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public EventResponse cancel(@Parameter(description = "Event id", example = "1") @PathVariable Long id) {
        return eventService.cancel(id);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an event", description = "Refused (409) while the event has confirmed registrations.")
    @ApiResponse(responseCode = "204", description = "Event deleted")
    @ApiResponse(responseCode = "404", description = "Event not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Event still has confirmed registrations",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> delete(@Parameter(description = "Event id", example = "1") @PathVariable Long id) {
        eventService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
