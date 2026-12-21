package com.mindease.web;

import com.mindease.domain.*;
import com.mindease.repo.*;
import com.mindease.security.CurrentUser;
import com.mindease.service.PrivacyService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@RestController
@RequestMapping("/api")
public class TherapistController {
    private final TherapistRepository therapists;
    private final SlotRepository slots;
    private final CurrentUser current;
    private final PrivacyService privacy;
    private final CheckInRepository checkIns;
    private final HealthRecordRepository records;
    private final ConsultationRepository consultations;

    public TherapistController(TherapistRepository therapists, SlotRepository slots, CurrentUser current, PrivacyService privacy,
                               CheckInRepository checkIns, HealthRecordRepository records, ConsultationRepository consultations) {
        this.therapists = therapists;
        this.slots = slots;
        this.current = current;
        this.privacy = privacy;
        this.checkIns = checkIns;
        this.records = records;
        this.consultations = consultations;
    }

    /** Verified therapists with their next open times. */
    @GetMapping("/therapists")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> list() {
        Instant after = Instant.now().plus(1, ChronoUnit.HOURS);
        return therapists.findByVerifiedTrue().stream().map(t -> {
            Map<String, Object> m = Views.therapist(t);
            m.put("slots", slots.findByTherapistIdAndBookedFalseAndStartsAtAfterOrderByStartsAt(t.getId(), after)
                    .stream().limit(15).map(Views::slot).toList());
            return m;
        }).toList();
    }

    @GetMapping("/therapist/me")
    @PreAuthorize("hasRole('THERAPIST')")
    @Transactional(readOnly = true)
    public Map<String, Object> me() {
        Therapist t = mine();
        Map<String, Object> m = Views.therapist(t);
        m.put("licenseNumber", t.getLicenseNumber());
        m.put("slots", slots.findByTherapistIdAndBookedFalseAndStartsAtAfterOrderByStartsAt(t.getId(), Instant.now())
                .stream().map(Views::slot).toList());
        return m;
    }

    public record SlotsIn(@NotEmpty @Size(max = 50) List<Instant> startsAt, @Min(15) @Max(180) int durationMinutes) {}

    @PostMapping("/therapist/slots")
    @PreAuthorize("hasRole('THERAPIST')")
    @Transactional
    public Map<String, Object> addSlots(@Valid @RequestBody SlotsIn in) {
        Therapist t = mine();
        int added = 0;
        for (Instant start : in.startsAt()) {
            if (start.isBefore(Instant.now())) continue;
            Slot s = new Slot();
            s.setTherapist(t);
            s.setStartsAt(start.truncatedTo(ChronoUnit.MINUTES));
            s.setDurationMinutes(in.durationMinutes());
            slots.save(s);
            added++;
        }
        return Map.of("added", added);
    }

    @DeleteMapping("/therapist/slots/{id}")
    @PreAuthorize("hasRole('THERAPIST')")
    @Transactional
    public Map<String, Object> removeSlot(@PathVariable long id) {
        Slot s = slots.findById(id).orElseThrow(() -> ApiException.notFound("Slot"));
        if (!s.getTherapist().getId().equals(mine().getId())) throw ApiException.notFound("Slot");
        if (s.isBooked()) throw ApiException.conflict("This time is booked. Cancel the session instead.");
        slots.delete(s);
        return Map.of("ok", true);
    }

    /** Patient history, only with the patient's consent on a booking. Every access is audit-logged. */
    @GetMapping("/therapist/patients/{patientId}/history")
    @PreAuthorize("hasRole('THERAPIST')")
    @Transactional
    public Map<String, Object> history(@PathVariable long patientId) {
        User me = current.get();
        privacy.requireHistoryAccess(me, patientId);
        Therapist t = mine();
        return Map.of(
                "checkIns", checkIns.findByUserIdOrderByCreatedAtDesc(patientId).stream().limit(20).map(Views::checkIn).toList(),
                "records", records.findByUserIdOrderByCreatedAtDesc(patientId).stream().map(Views::record).toList(),
                "consultations", consultations.findByPatientIdAndTherapistIdOrderByCreatedAtDesc(patientId, t.getId())
                        .stream().map(c -> Views.consultation(c, me)).toList());
    }

    private Therapist mine() {
        return therapists.findByUserId(current.get().getId()).orElseThrow(() -> ApiException.notFound("Therapist profile"));
    }
}
