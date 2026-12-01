package com.campusflow.event.service;

import com.campusflow.event.dto.RegistrationRequest;
import com.campusflow.event.dto.RegistrationResponse;
import com.campusflow.event.entity.Event;
import com.campusflow.event.entity.EventRegistration;
import com.campusflow.event.entity.EventStatus;
import com.campusflow.event.exception.ConflictException;
import com.campusflow.event.exception.ResourceNotFoundException;
import com.campusflow.event.mapper.EventMapper;
import com.campusflow.event.messaging.EventMessagePublisher;
import com.campusflow.event.messaging.RegistrationConfirmedMessage;
import com.campusflow.event.repository.EventRegistrationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class RegistrationService {

    private final EventRegistrationRepository registrationRepository;
    private final EventService eventService;
    private final UserVerificationService userVerificationService;
    private final EventMessagePublisher messagePublisher;

    public RegistrationService(EventRegistrationRepository registrationRepository, EventService eventService,
                               UserVerificationService userVerificationService,
                               EventMessagePublisher messagePublisher) {
        this.registrationRepository = registrationRepository;
        this.eventService = eventService;
        this.userVerificationService = userVerificationService;
        this.messagePublisher = messagePublisher;
    }

    /** Registers a student: the event must be published, not finished, not full, and not already booked. */
    public RegistrationResponse register(Long eventId, RegistrationRequest request) {
        Event event = eventService.getEvent(eventId); // 404 if the event does not exist
        userVerificationService.checkUserExists(request.studentId(), "student");
        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new ConflictException("Registrations are only open for PUBLISHED events");
        }
        if (event.getEndDate().isBefore(LocalDateTime.now())) {
            throw new ConflictException("This event is already over");
        }
        if (registrationRepository.existsByEventIdAndStudentId(eventId, request.studentId())) {
            throw new ConflictException("Student " + request.studentId() + " is already registered to this event");
        }
        if (eventService.countConfirmed(eventId) >= event.getCapacity()) {
            throw new ConflictException("This event is full");
        }
        EventRegistration registration = new EventRegistration(event, request.studentId());
        EventRegistration saved = registrationRepository.save(registration);
        messagePublisher.publishRegistrationConfirmed(new RegistrationConfirmedMessage(saved.getId(), event.getId(),
                event.getTitle(), saved.getStudentId(), saved.getRegisteredAt()));
        return EventMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<RegistrationResponse> findByEvent(Long eventId) {
        eventService.getEvent(eventId); // 404 if the event does not exist
        return registrationRepository.findByEventIdOrderByRegisteredAtAscIdAsc(eventId).stream()
                .map(EventMapper::toResponse).toList();
    }

    /** Removes the registration, which frees a seat. */
    public void delete(Long id) {
        EventRegistration registration = registrationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Registration", id));
        registrationRepository.delete(registration);
    }
}
