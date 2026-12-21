package com.mindease.repo;

import com.mindease.domain.Slot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface SlotRepository extends JpaRepository<Slot, Long> {
    List<Slot> findByTherapistIdAndBookedFalseAndStartsAtAfterOrderByStartsAt(Long therapistId, Instant after);
}
