package tn.esprit.reservation.reservation.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.reservation.common.exception.ConflictException;
import tn.esprit.reservation.common.exception.ResourceNotFoundException;
import tn.esprit.reservation.reservation.dto.RoomAvailabilityResponse;
import tn.esprit.reservation.reservation.dto.RoomRequest;
import tn.esprit.reservation.reservation.dto.RoomResponse;
import tn.esprit.reservation.reservation.entity.Room;
import tn.esprit.reservation.reservation.entity.RoomStatus;
import tn.esprit.reservation.reservation.mapper.ReservationMapper;
import tn.esprit.reservation.reservation.repository.ReservationRepository;
import tn.esprit.reservation.reservation.repository.RoomRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class RoomService {

    private final RoomRepository roomRepository;
    private final ReservationRepository reservationRepository;

    public RoomService(RoomRepository roomRepository, ReservationRepository reservationRepository) {
        this.roomRepository = roomRepository;
        this.reservationRepository = reservationRepository;
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> findAll() {
        return roomRepository.findAll().stream().map(ReservationMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RoomResponse findById(Long id) {
        return ReservationMapper.toResponse(getRoom(id));
    }

    @Transactional(readOnly = true)
    public RoomAvailabilityResponse availability(Long id, LocalDateTime startDateTime, LocalDateTime endDateTime) {
        ReservationSlot slot = new ReservationSlot(startDateTime, endDateTime);
        Room room = getRoom(id);
        boolean available = room.getStatus() == RoomStatus.AVAILABLE
                && !reservationRepository.existsOverlapping(id, slot.startDateTime(), slot.endDateTime());
        return new RoomAvailabilityResponse(id, slot.startDateTime(), slot.endDateTime(), available);
    }

    public RoomResponse create(RoomRequest request) {
        return ReservationMapper.toResponse(roomRepository.save(ReservationMapper.toEntity(request)));
    }

    public RoomResponse update(Long id, RoomRequest request) {
        Room room = lockRoom(id);
        ReservationMapper.updateEntity(room, request);
        return ReservationMapper.toResponse(room);
    }

    public void delete(Long id) {
        Room room = lockRoom(id);
        if (reservationRepository.existsByRoom_Id(id)) {
            throw new ConflictException("Room " + id + " has reservations");
        }
        roomRepository.delete(room);
    }

    Room lockRoom(Long id) {
        return roomRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room", id));
    }

    private Room getRoom(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room", id));
    }
}
