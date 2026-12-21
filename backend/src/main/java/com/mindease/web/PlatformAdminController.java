package com.mindease.web;

import com.mindease.domain.Therapist;
import com.mindease.repo.TherapistRepository;
import com.mindease.service.StatsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class PlatformAdminController {
    private final StatsService stats;
    private final TherapistRepository therapists;

    public PlatformAdminController(StatsService stats, TherapistRepository therapists) {
        this.stats = stats;
        this.therapists = therapists;
    }

    @GetMapping("/stats")
    public Map<String, Object> stats(@RequestParam(defaultValue = "30") int days) {
        return stats.platform(Math.max(1, Math.min(days, 365)));
    }

    @GetMapping("/therapists")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> therapists() {
        return therapists.findAll().stream().map(t -> {
            Map<String, Object> m = Views.therapist(t);
            m.put("email", t.getUser().getEmail());
            m.put("licenseNumber", t.getLicenseNumber());
            return m;
        }).toList();
    }

    @PostMapping("/therapists/{id}/verify")
    @Transactional
    public Map<String, Object> verify(@PathVariable long id, @RequestParam(defaultValue = "true") boolean verified) {
        Therapist t = therapists.findById(id).orElseThrow(() -> ApiException.notFound("Therapist"));
        t.setVerified(verified);
        return Views.therapist(t);
    }
}
