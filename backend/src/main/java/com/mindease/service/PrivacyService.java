package com.mindease.service;

import com.mindease.domain.*;
import com.mindease.repo.*;
import com.mindease.web.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Data-subject rights: export everything, delete everything, withdraw consent; therapist access with consent + audit. */
@Service
public class PrivacyService {
    private final UserRepository users;
    private final CheckInRepository checkIns;
    private final HealthRecordRepository records;
    private final ConsultationRepository consultations;
    private final AllowanceRepository allowance;
    private final EventRepository events;
    private final AuditLogRepository audit;
    private final TherapistRepository therapists;

    public PrivacyService(UserRepository users, CheckInRepository checkIns, HealthRecordRepository records,
                          ConsultationRepository consultations, AllowanceRepository allowance, EventRepository events,
                          AuditLogRepository audit, TherapistRepository therapists) {
        this.users = users;
        this.checkIns = checkIns;
        this.records = records;
        this.consultations = consultations;
        this.allowance = allowance;
        this.events = events;
        this.audit = audit;
        this.therapists = therapists;
    }

    /** A therapist may read a patient's history only with an active booking where the patient opted to share. */
    public void requireHistoryAccess(User therapistUser, long patientId) {
        Therapist t = therapists.findByUserId(therapistUser.getId()).orElseThrow(() -> ApiException.forbidden("Therapists only."));
        boolean consented = consultations.findByPatientIdAndTherapistIdOrderByCreatedAtDesc(patientId, t.getId()).stream()
                .anyMatch(c -> c.isShareHistory() && c.getStatus() != ConsultationStatus.CANCELLED);
        if (!consented) throw ApiException.forbidden("This person hasn't shared their history with you.");
        audit.save(new AuditLog(therapistUser.getId(), patientId, "view_history"));
    }

    public List<AuditLog> accessLog(User u) {
        return audit.findBySubjectUserIdOrderByCreatedAtDesc(u.getId());
    }

    @Transactional
    public void withdrawHealthConsent(User u) {
        u.setHealthDataConsentAt(null);
        users.save(u);
    }

    @Transactional
    public void grantHealthConsent(User u) {
        u.setHealthDataConsentAt(java.time.Instant.now());
        users.save(u);
    }

    @Transactional
    public void deleteAccount(User u) {
        if (u.getRole() == Role.THERAPIST || u.getRole() == Role.ORG_ADMIN) {
            throw ApiException.badRequest("Please contact support to close this account so people relying on it are taken care of.");
        }
        for (Consultation c : consultations.findByPatientIdOrderByCreatedAtDesc(u.getId())) {
            if (c.getStatus() == ConsultationStatus.REQUESTED || c.getStatus() == ConsultationStatus.CONFIRMED) c.getSlot().setBooked(false);
            consultations.delete(c);
        }
        checkIns.deleteByUserId(u.getId());
        records.deleteByUserId(u.getId());
        // Keep the employer's spend totals but unlink them from the person.
        for (AllowanceEntry e : allowance.findByUserId(u.getId())) e.setUser(null);
        events.anonymizeUser(u.getId());
        users.delete(u);
    }
}
