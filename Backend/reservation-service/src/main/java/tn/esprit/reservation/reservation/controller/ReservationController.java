package tn.esprit.reservation.reservation.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.reservation.reservation.dto.ReservationRequest;
import tn.esprit.reservation.reservation.dto.ReservationResponse;
import tn.esprit.reservation.reservation.service.ReservationService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping({"/api/reservations", "/reservations"})
@Tag(name = "Reservations", description = "Manage room reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping
    @Operation(summary = "List reservations")
    public List<ReservationResponse> findAll() {
        return reservationService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a reservation by ID")
    public ReservationResponse findById(@PathVariable Long id) {
        return reservationService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Request a room reservation")
    public ResponseEntity<ReservationResponse> create(@Valid @RequestBody ReservationRequest request) {
        ReservationResponse created = reservationService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}/confirm")
    @Operation(summary = "Confirm a pending reservation")
    public ReservationResponse confirm(@PathVariable Long id) {
        return reservationService.confirm(id);
    }

    @PutMapping("/{id}/reject")
    @Operation(summary = "Reject a pending reservation")
    public ReservationResponse reject(@PathVariable Long id) {
        return reservationService.reject(id);
    }

    @PutMapping("/{id}/cancel")
    @Operation(summary = "Cancel a pending or confirmed reservation")
    public ReservationResponse cancel(@PathVariable Long id) {
        return reservationService.cancel(id);
    }
}
