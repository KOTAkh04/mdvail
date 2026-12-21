package com.mindease.web;

import com.mindease.ai.SafetyScreen;
import com.mindease.service.Legal;
import com.mindease.service.StatsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
public class PublicController {
    private final StatsService stats;
    private final SafetyScreen safety;

    public PublicController(StatsService stats, SafetyScreen safety) {
        this.stats = stats;
        this.safety = safety;
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return stats.publicSummary();
    }

    @GetMapping("/helplines")
    public List<SafetyScreen.Helpline> helplines(@RequestParam(defaultValue = "IN") String country) {
        return safety.helplines(country);
    }

    @GetMapping("/legal")
    public Map<String, Object> legal() {
        return Map.of("termsVersion", Legal.TERMS_VERSION, "minimumAge", Legal.MIN_AGE);
    }
}
