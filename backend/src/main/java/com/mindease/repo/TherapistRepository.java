package com.mindease.repo;

import com.mindease.domain.Therapist;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TherapistRepository extends JpaRepository<Therapist, Long> {
    List<Therapist> findByVerifiedTrue();
    Optional<Therapist> findByUserId(Long userId);
}
