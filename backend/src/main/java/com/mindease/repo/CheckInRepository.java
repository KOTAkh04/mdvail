package com.mindease.repo;

import com.mindease.domain.CheckIn;
import com.mindease.domain.RiskTier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface CheckInRepository extends JpaRepository<CheckIn, Long> {
    List<CheckIn> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<CheckIn> findTop5ByUserIdOrderByCreatedAtDesc(Long userId);
    List<CheckIn> findByOrganizationIdAndCreatedAtAfter(Long organizationId, Instant after);
    List<CheckIn> findByCreatedAtAfter(Instant after);
    long countByRiskTier(RiskTier tier);
    void deleteByUserId(Long userId);
    long countByUserIdAndCreatedAtAfter(Long userId, Instant after);

    @Query("select count(distinct c.user.id) from CheckIn c where c.createdAt > ?1")
    long countDistinctUsersSince(Instant since);
}
