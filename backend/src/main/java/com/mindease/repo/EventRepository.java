package com.mindease.repo;

import com.mindease.domain.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {
    long countByName(String name);
    long countByNameAndCreatedAtAfter(String name, Instant after);
    List<Event> findByCreatedAtAfter(Instant after);

    /** "Active" = a member did something meaningful: checked in or booked a session. */
    @Query("select count(distinct e.userId) from Event e where e.createdAt > ?1 and e.userId is not null and e.name in ('checkin', 'consultation_booked')")
    long countActiveUsersSince(Instant since);

    @Modifying
    @Query("update Event e set e.userId = null where e.userId = ?1")
    void anonymizeUser(Long userId);
}
