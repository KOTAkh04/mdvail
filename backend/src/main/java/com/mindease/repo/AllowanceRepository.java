package com.mindease.repo;

import com.mindease.domain.AllowanceEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface AllowanceRepository extends JpaRepository<AllowanceEntry, Long> {
    @Query("select coalesce(sum(a.delta), 0) from AllowanceEntry a where a.user.id = ?1 and a.createdAt >= ?2")
    int sumDeltaForUserSince(Long userId, Instant since);

    @Query("select coalesce(sum(a.amountInr), 0) from AllowanceEntry a where a.organizationId = ?1 and a.createdAt >= ?2")
    long sumAmountForOrgSince(Long organizationId, Instant since);

    List<AllowanceEntry> findByUserId(Long userId);
}
