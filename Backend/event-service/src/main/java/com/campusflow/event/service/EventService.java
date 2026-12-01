package com.campusflow.event.service;

import com.campusflow.event.dto.EventRequest;
import com.campusflow.event.dto.EventResponse;
import com.campusflow.event.entity.Event;
import com.campusflow.event.entity.EventStatus;
import com.campusflow.event.entity.RegistrationStatus;
import com.campusflow.event.exception.BadRequestException;
import com.campusflow.event.exception.ConflictException;
import com.campusflow.event.exception.ResourceNotFoundException;
import com.campusflow.event.mapper.EventMapper;
import com.campusflow.event.messaging.EventCancelledMessage;
import com.campusflow.event.messaging.EventMessagePublisher;
import com.campusflow.event.messaging.EventPublishedMessage;
import com.campusflow.event.repository.EventRegistrationRepository;
import com.campusflow.event.repository.EventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class EventService {

    private final EventRepository eventRepository;
    private final EventRegistrationRepository registrationRepository;
    private final EventCategoryService categoryService;
    private final UserVerificationService userVerificationService;
    private final EventMessagePublisher messagePublisher;

    public EventService(EventRepository eventRepository,
                        EventRegistrationRepository registrationRepository,
                        EventCategoryService categoryService,
                        UserVerificationService userVerificationService,
                        EventMessagePublisher messagePublisher) {
        this.eventRepository = eventRepository;
        this.registrationRepository = registrationRepository;
        this.categoryService = categoryService;
        this.userVerificationService = userVerificationService;
        this.messagePublisher = messagePublisher;
    }

    /** Lists events (soonest first), optionally filtered by status and/or category. */
    @Transactional(readOnly = true)
    public List<EventResponse> search(EventStatus status, Long categoryId) {
        if (categoryId != null) {
            categoryService.getCategory(categoryId); // 404 if the category does not exist
        }
        return eventRepository.search(status, categoryId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public EventResponse findById(Long id) {
        return toResponse(getEvent(id));
    }

    /** A new event is a DRAFT until it is published. */
    public EventResponse create(EventRequest request) {
        userVerificationService.checkUserExists(request.organizerId(), "organizer");
        checkDates(request);
        Event event = new Event();
        EventMapper.updateEntity(event, request, categoryService.getCategory(request.categoryId()));
        event.setStatus(EventStatus.DRAFT);
        return toResponse(eventRepository.save(event));
    }

    public EventResponse update(Long id, EventRequest request) {
        Event event = getEvent(id);
        if (event.getStatus() == EventStatus.CANCELLED) {
            throw new ConflictException("A cancelled event cannot be modified");
        }
        checkDates(request);
        long confirmed = countConfirmed(id);
        if (request.capacity() < confirmed) {
            throw new ConflictException("Capacity cannot be lower than the " + confirmed
                    + " confirmed registrations");
        }
        if (!event.getOrganizerId().equals(request.organizerId())) {
            userVerificationService.checkUserExists(request.organizerId(), "organizer");
        }
        EventMapper.updateEntity(event, request, categoryService.getCategory(request.categoryId()));
        return toResponse(event);
    }

    /** DRAFT -> PUBLISHED: registrations become possible. */
    public EventResponse publish(Long id) {
        Event event = getEvent(id);
        if (event.getStatus() != EventStatus.DRAFT) {
            throw new ConflictException("Only a DRAFT event can be published (current status: "
                    + event.getStatus() + ")");
        }
        event.setStatus(EventStatus.PUBLISHED);
        messagePublisher.publishEventPublished(new EventPublishedMessage(event.getId(), event.getTitle(),
                event.getLocation(), event.getStartDate(), event.getEndDate(), event.getOrganizerId(),
                event.getCategory().getId()));
        return toResponse(event);
    }

    /** Cancels the event and all its confirmed registrations. */
    public EventResponse cancel(Long id) {
        Event event = getEvent(id);
        if (event.getStatus() == EventStatus.CANCELLED) {
            throw new ConflictException("Event " + id + " is already cancelled");
        }
        List<Long> studentIds = registrationRepository.findByEventIdAndStatus(id, RegistrationStatus.CONFIRMED)
                .stream()
                .map(registration -> {
                    registration.setStatus(RegistrationStatus.CANCELLED);
                    return registration.getStudentId();
                })
                .toList();
        event.setStatus(EventStatus.CANCELLED);
        messagePublisher.publishEventCancelled(new EventCancelledMessage(event.getId(), event.getTitle(),
                java.time.LocalDateTime.now(), studentIds));
        return toResponse(event);
    }

    /** An event that still has confirmed registrations must be cancelled first. */
    public void delete(Long id) {
        Event event = getEvent(id);
        if (countConfirmed(id) > 0) {
            throw new ConflictException("Event " + id + " still has confirmed registrations; cancel it first");
        }
        eventRepository.delete(event);
    }

    Event getEvent(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event", id));
    }

    long countConfirmed(Long eventId) {
        return registrationRepository.countByEventIdAndStatus(eventId, RegistrationStatus.CONFIRMED);
    }

    private EventResponse toResponse(Event event) {
        return EventMapper.toResponse(event, (int) countConfirmed(event.getId()));
    }

    private void checkDates(EventRequest request) {
        if (!request.endDate().isAfter(request.startDate())) {
            throw new BadRequestException("endDate must be after startDate");
        }
    }
}
