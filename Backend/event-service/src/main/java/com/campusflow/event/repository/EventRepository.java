package com.campusflow.event.repository;

import com.campusflow.event.entity.Event;
import com.campusflow.event.entity.EventStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    /** Optional filters: a null parameter means "no filter". Category is fetched to avoid N+1 queries. */
    @Query("""
            select e from Event e join fetch e.category c
            where (:status is null or e.status = :status)
              and (:categoryId is null or c.id = :categoryId)
            order by e.startDate asc, e.id asc
            """)
    List<Event> search(@Param("status") EventStatus status, @Param("categoryId") Long categoryId);

    boolean existsByCategoryId(Long categoryId);
}
