package com.mindease.web;

import com.mindease.domain.Organization;
import com.mindease.domain.User;
import com.mindease.repo.OrganizationRepository;
import com.mindease.security.CurrentUser;
import com.mindease.service.StatsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** HR / wellbeing lead. Sees anonymous aggregates only, never an individual. */
@RestController
@RequestMapping("/api/org")
@PreAuthorize("hasRole('ORG_ADMIN')")
public class OrgAdminController {
    private final CurrentUser current;
    private final StatsService stats;
    private final OrganizationRepository orgs;

    public OrgAdminController(CurrentUser current, StatsService stats, OrganizationRepository orgs) {
        this.current = current;
        this.stats = stats;
        this.orgs = orgs;
    }

    @GetMapping("/stats")
    @Transactional(readOnly = true)
    public Map<String, Object> stats() {
        return stats.organization(org());
    }

    public record SettingsIn(@Min(0) @Max(52) Integer sessionsPerMemberPerYear, @Min(0) Integer coveredAmountPerSessionInr, String emailDomain) {}

    @PatchMapping("/settings")
    @Transactional
    public Map<String, Object> settings(@Valid @RequestBody SettingsIn in) {
        Organization o = org();
        if (in.sessionsPerMemberPerYear() != null) o.setSessionsPerMemberPerYear(in.sessionsPerMemberPerYear());
        if (in.coveredAmountPerSessionInr() != null) o.setCoveredAmountPerSessionInr(in.coveredAmountPerSessionInr());
        if (in.emailDomain() != null) o.setEmailDomain(in.emailDomain().isBlank() ? null : in.emailDomain().trim().toLowerCase().replaceFirst("^@", ""));
        orgs.save(o);
        return stats.organization(o);
    }

    private Organization org() {
        User u = current.get();
        if (u.getOrganization() == null) throw ApiException.notFound("Organization");
        return orgs.findById(u.getOrganization().getId()).orElseThrow(() -> ApiException.notFound("Organization"));
    }
}
