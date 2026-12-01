package com.campusflow.event.repository;

import com.campusflow.event.entity.EventRegistration;
import com.campusflow.event.entity.RegistrationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EventRegistrationRepository extends JpaRepository<EventRegistration, Long> {

    List<EventRegistration> findByEventIdOrderByRegisteredAtAscIdAsc(Long eventId);

    List<EventRegistration> findByEventIdAndStatus(Long eventId, RegistrationStatus status);

    long countByEventIdAndStatus(Long eventId, RegistrationStatus status);

    boolean existsByEventIdAndStudentId(Long eventId, Long studentId);
}
