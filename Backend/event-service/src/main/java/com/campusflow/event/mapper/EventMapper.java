package com.campusflow.event.mapper;

import com.campusflow.event.dto.EventCategoryRequest;
import com.campusflow.event.dto.EventCategoryResponse;
import com.campusflow.event.dto.EventRequest;
import com.campusflow.event.dto.EventResponse;
import com.campusflow.event.dto.RegistrationResponse;
import com.campusflow.event.entity.Event;
import com.campusflow.event.entity.EventCategory;
import com.campusflow.event.entity.EventRegistration;

/** Converts between entities and DTOs. */
public final class EventMapper {

    private EventMapper() {
    }

    // ---- EventCategory ----

    public static EventCategory toEntity(EventCategoryRequest request) {
        return new EventCategory(request.name().trim(), request.description());
    }

    public static void updateEntity(EventCategory category, EventCategoryRequest request) {
        category.setName(request.name().trim());
        category.setDescription(request.description());
    }

    public static EventCategoryResponse toResponse(EventCategory category) {
        return new EventCategoryResponse(category.getId(), category.getName(), category.getDescription());
    }

    // ---- Event ----

    /** Copies the request fields onto the event. The category is loaded by the service. */
    public static void updateEntity(Event event, EventRequest request, EventCategory category) {
        event.setTitle(request.title().trim());
        event.setDescription(request.description());
        event.setLocation(request.location().trim());
        event.setStartDate(request.startDate());
        event.setEndDate(request.endDate());
        event.setCapacity(request.capacity());
        event.setOrganizerId(request.organizerId());
        event.setCategory(category);
    }

    public static EventResponse toResponse(Event event, int registeredCount) {
        return new EventResponse(event.getId(), event.getTitle(), event.getDescription(), event.getLocation(),
                event.getStartDate(), event.getEndDate(), event.getCapacity(), registeredCount,
                Math.max(0, event.getCapacity() - registeredCount), event.getStatus(),
                event.getOrganizerId(), event.getCreatedAt(), toResponse(event.getCategory()));
    }

    // ---- EventRegistration ----

    public static RegistrationResponse toResponse(EventRegistration registration) {
        return new RegistrationResponse(registration.getId(), registration.getEvent().getId(),
                registration.getStudentId(), registration.getStatus(), registration.getRegisteredAt());
    }
}
