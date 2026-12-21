package com.mindease.web;

import com.mindease.domain.HealthRecord;
import com.mindease.domain.User;
import com.mindease.repo.CheckInRepository;
import com.mindease.repo.HealthRecordRepository;
import com.mindease.security.CurrentUser;
import com.mindease.service.BookingService;
import com.mindease.service.PrivacyService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The member's own health records and privacy controls. */
@RestController
@RequestMapping("/api/me")
public class MeController {
    private final CurrentUser current;
    private final HealthRecordRepository records;
    private final CheckInRepository checkIns;
    private final BookingService booking;
    private final PrivacyService privacy;

    public MeController(CurrentUser current, HealthRecordRepository records, CheckInRepository checkIns,
                        BookingService booking, PrivacyService privacy) {
        this.current = current;
        this.records = records;
        this.checkIns = checkIns;
        this.booking = booking;
        this.privacy = privacy;
    }

    public record RecordIn(@Pattern(regexp = "condition|medication|allergy|therapy|other") String kind,
                           @NotBlank @Size(max = 200) String title, @Size(max = 4000) String details) {}

    @GetMapping("/records")
    public List<Map<String, Object>> records() {
        return records.findByUserIdOrderByCreatedAtDesc(current.get().getId()).stream().map(Views::record).toList();
    }

    @PostMapping("/records")
    public Map<String, Object> addRecord(@Valid @RequestBody RecordIn in) {
        User u = current.get();
        if (u.getHealthDataConsentAt() == null) throw ApiException.forbidden("Please give consent to process health data first.");
        HealthRecord r = new HealthRecord();
        r.setUser(u);
        r.setKind(in.kind());
        r.setTitle(in.title());
        r.setDetails(in.details());
        return Views.record(records.save(r));
    }

    @DeleteMapping("/records/{id}")
    public Map<String, Object> deleteRecord(@PathVariable long id) {
        HealthRecord r = records.findById(id).orElseThrow(() -> ApiException.notFound("Record"));
        if (!r.getUser().getId().equals(current.get().getId())) throw ApiException.notFound("Record");
        records.delete(r);
        return Map.of("ok", true);
    }

    /** Everything we hold about the person, in one JSON file (right to access / portability). */
    @GetMapping("/export")
    @Transactional(readOnly = true)
    public Map<String, Object> export() {
        User u = current.get();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("exportedAt", Instant.now().toString());
        out.put("account", Views.user(u));
        out.put("checkIns", checkIns.findByUserIdOrderByCreatedAtDesc(u.getId()).stream().map(Views::checkIn).toList());
        out.put("healthRecords", records());
        out.put("sessions", booking.listFor(u).stream().map(c -> Views.consultation(c, u)).toList());
        out.put("whoAccessedMyHistory", privacy.accessLog(u).stream()
                .map(a -> Map.of("actorId", a.getActorId(), "action", a.getAction(), "at", a.getCreatedAt().toString())).toList());
        return out;
    }

    @GetMapping("/access-log")
    public List<Map<String, Object>> accessLog() {
        return privacy.accessLog(current.get()).stream()
                .map(a -> Map.<String, Object>of("actorId", a.getActorId(), "action", a.getAction(), "at", a.getCreatedAt().toString())).toList();
    }

    public record ConsentIn(boolean healthData) {}

    @PostMapping("/consent")
    public Map<String, Object> consent(@RequestBody ConsentIn in) {
        User u = current.get();
        if (in.healthData()) privacy.grantHealthConsent(u); else privacy.withdrawHealthConsent(u);
        return Views.user(u);
    }

    @DeleteMapping
    public Map<String, Object> deleteAccount() {
        privacy.deleteAccount(current.get());
        return Map.of("ok", true);
    }
}
