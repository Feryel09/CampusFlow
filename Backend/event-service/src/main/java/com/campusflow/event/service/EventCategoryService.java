package com.campusflow.event.service;

import com.campusflow.event.dto.EventCategoryRequest;
import com.campusflow.event.dto.EventCategoryResponse;
import com.campusflow.event.entity.EventCategory;
import com.campusflow.event.exception.ConflictException;
import com.campusflow.event.exception.ResourceNotFoundException;
import com.campusflow.event.mapper.EventMapper;
import com.campusflow.event.repository.EventCategoryRepository;
import com.campusflow.event.repository.EventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class EventCategoryService {

    private final EventCategoryRepository categoryRepository;
    private final EventRepository eventRepository;

    public EventCategoryService(EventCategoryRepository categoryRepository, EventRepository eventRepository) {
        this.categoryRepository = categoryRepository;
        this.eventRepository = eventRepository;
    }

    @Transactional(readOnly = true)
    public List<EventCategoryResponse> findAll() {
        return categoryRepository.findAll().stream().map(EventMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public EventCategoryResponse findById(Long id) {
        return EventMapper.toResponse(getCategory(id));
    }

    public EventCategoryResponse create(EventCategoryRequest request) {
        if (categoryRepository.existsByNameIgnoreCase(request.name().trim())) {
            throw new ConflictException("A category named '" + request.name() + "' already exists");
        }
        return EventMapper.toResponse(categoryRepository.save(EventMapper.toEntity(request)));
    }

    public EventCategoryResponse update(Long id, EventCategoryRequest request) {
        EventCategory category = getCategory(id);
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(request.name().trim(), id)) {
            throw new ConflictException("A category named '" + request.name() + "' already exists");
        }
        EventMapper.updateEntity(category, request);
        return EventMapper.toResponse(category);
    }

    /** A category that still has events cannot be deleted. */
    public void delete(Long id) {
        EventCategory category = getCategory(id);
        if (eventRepository.existsByCategoryId(id)) {
            throw new ConflictException("Category " + id + " still has events; delete or move them first");
        }
        categoryRepository.delete(category);
    }

    EventCategory getCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event category", id));
    }
}
