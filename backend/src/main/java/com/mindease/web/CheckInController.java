package com.mindease.web;

import com.mindease.ai.CheckInInput;
import com.mindease.domain.Role;
import com.mindease.domain.User;
import com.mindease.repo.CheckInRepository;
import com.mindease.security.CurrentUser;
import com.mindease.service.RecommendationAgent;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/check-ins")
public class CheckInController {
    private final RecommendationAgent agent;
    private final CheckInRepository checkIns;
    private final CurrentUser current;

    public CheckInController(RecommendationAgent agent, CheckInRepository checkIns, CurrentUser current) {
        this.agent = agent;
        this.checkIns = checkIns;
        this.current = current;
    }

    public record CheckInIn(@Min(1) @Max(10) int mood,
                            @Min(0) @Max(3) int phq1, @Min(0) @Max(3) int phq2,
                            @Min(0) @Max(3) int gad1, @Min(0) @Max(3) int gad2,
                            @Size(max = 4000) String feelingsText) {}

    @PostMapping
    public Map<String, Object> create(@Valid @RequestBody CheckInIn in) {
        User u = current.get();
        if (u.getRole() != Role.EMPLOYEE) throw ApiException.forbidden("Check-ins are for members.");
        if (u.getHealthDataConsentAt() == null) throw ApiException.forbidden("Please give consent to process wellbeing data before checking in.");
        var result = agent.process(u, new CheckInInput(in.mood(), in.phq1(), in.phq2(), in.gad1(), in.gad2(),
                in.feelingsText() == null ? null : in.feelingsText().strip()));
        return Views.agentResult(result);
    }

    @GetMapping
    public List<Map<String, Object>> mine() {
        return checkIns.findByUserIdOrderByCreatedAtDesc(current.get().getId()).stream().map(Views::checkIn).toList();
    }
}
