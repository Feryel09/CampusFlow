package tn.esprit.reservation.reservation.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.reservation.common.exception.ConflictException;
import tn.esprit.reservation.common.exception.ResourceNotFoundException;
import tn.esprit.reservation.reservation.dto.ReservationRequest;
import tn.esprit.reservation.reservation.dto.ReservationResponse;
import tn.esprit.reservation.reservation.entity.Reservation;
import tn.esprit.reservation.reservation.entity.ReservationStatus;
import tn.esprit.reservation.reservation.entity.Room;
import tn.esprit.reservation.reservation.entity.RoomStatus;
import tn.esprit.reservation.reservation.event.ReservationEventOutbox;
import tn.esprit.reservation.reservation.event.ReservationEventType;
import tn.esprit.reservation.reservation.mapper.ReservationMapper;
import tn.esprit.reservation.reservation.repository.ReservationRepository;

import java.util.List;

@Service
@Transactional
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final RoomService roomService;
    private final ReservationEventOutbox eventOutbox;

    public ReservationService(ReservationRepository reservationRepository, RoomService roomService,
                              ReservationEventOutbox eventOutbox) {
        this.reservationRepository = reservationRepository;
        this.roomService = roomService;
        this.eventOutbox = eventOutbox;
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> findAll() {
        return reservationRepository.findAll().stream().map(ReservationMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ReservationResponse findById(Long id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation", id));
        return ReservationMapper.toResponse(reservation);
    }

    public ReservationResponse create(ReservationRequest request) {
        ReservationSlot slot = new ReservationSlot(request.startDateTime(), request.endDateTime());

        // Hold the room lock through the overlap check and insert to serialize bookings for this room.
        Room room = roomService.lockRoom(request.roomId());
        if (room.getStatus() != RoomStatus.AVAILABLE) {
            throw new ConflictException("Room " + room.getId() + " is unavailable");
        }
        if (reservationRepository.existsOverlapping(room.getId(), slot.startDateTime(), slot.endDateTime())) {
            throw new ConflictException("The room already has a reservation for this time slot");
        }

        Reservation reservation = reservationRepository.save(ReservationMapper.toEntity(room, request));
        eventOutbox.enqueue(reservation, ReservationEventType.REQUESTED);
        return ReservationMapper.toResponse(reservation);
    }

    public ReservationResponse confirm(Long id) {
        return changeStatus(id, ReservationEventType.CONFIRMED);
    }

    public ReservationResponse reject(Long id) {
        return changeStatus(id, ReservationEventType.REJECTED);
    }

    public ReservationResponse cancel(Long id) {
        return changeStatus(id, ReservationEventType.CANCELLED);
    }

    private ReservationResponse changeStatus(Long id, ReservationEventType eventType) {
        Reservation reservation = reservationRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation", id));
        ReservationStatus current = reservation.getStatus();
        ReservationStatus target = eventType.status();
        boolean cancellingConfirmed = target == ReservationStatus.CANCELLED && current == ReservationStatus.CONFIRMED;
        if (current != ReservationStatus.PENDING && !cancellingConfirmed) {
            throw new ConflictException("Cannot change a " + current + " reservation to " + target);
        }
        reservation.setStatus(target);
        eventOutbox.enqueue(reservation, eventType);
        return ReservationMapper.toResponse(reservation);
    }
}
