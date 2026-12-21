package com.mindease.service;

import com.mindease.domain.*;
import com.mindease.repo.*;
import com.mindease.web.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Booking, status changes and the employer-funded session allowance. */
@Service
public class BookingService {
    /** Anti-hoarding: at most this many upcoming sessions per person. */
    static final int MAX_ACTIVE_BOOKINGS = 2;
    /** Late cancellations by the employee don't return the employer credit. */
    static final long FREE_CANCEL_HOURS = 12;

    private static final SecureRandom RANDOM = new SecureRandom();

    private final SlotRepository slots;
    private final ConsultationRepository consultations;
    private final AllowanceRepository allowance;
    private final TherapistRepository therapists;
    private final CheckInRepository checkIns;
    private final EventService events;

    public BookingService(SlotRepository slots, ConsultationRepository consultations, AllowanceRepository allowance,
                          TherapistRepository therapists, CheckInRepository checkIns, EventService events) {
        this.slots = slots;
        this.consultations = consultations;
        this.allowance = allowance;
        this.therapists = therapists;
        this.checkIns = checkIns;
        this.events = events;
    }

    public record AllowanceStatus(int perYear, int used, int remaining, int coveredAmountInr) {}

    public AllowanceStatus allowanceFor(User u) {
        Organization org = u.getOrganization();
        if (org == null || u.getRole() != Role.EMPLOYEE) return new AllowanceStatus(0, 0, 0, 0);
        int used = -allowance.sumDeltaForUserSince(u.getId(), startOfYear());
        return new AllowanceStatus(org.getSessionsPerMemberPerYear(), used,
                Math.max(0, org.getSessionsPerMemberPerYear() - used), org.getCoveredAmountPerSessionInr());
    }

    @Transactional
    public Consultation book(User patient, long slotId, String reason, boolean shareHistory, Long fromCheckInId, boolean useAllowance) {
        if (patient.getRole() != Role.EMPLOYEE) throw ApiException.forbidden("Only members can book sessions.");
        if (patient.getHealthDataConsentAt() == null) throw ApiException.forbidden("Please give consent to process wellbeing data first.");
        long active = consultations.countByPatientIdAndStatusIn(patient.getId(), EnumSet.of(ConsultationStatus.REQUESTED, ConsultationStatus.CONFIRMED));
        if (active >= MAX_ACTIVE_BOOKINGS) {
            throw ApiException.conflict("You already have " + MAX_ACTIVE_BOOKINGS + " upcoming sessions. Finish or cancel one to book another.");
        }
        Slot slot = slots.findById(slotId).orElseThrow(() -> ApiException.notFound("Time slot"));
        if (slot.isBooked() || slot.getStartsAt().isBefore(Instant.now().plus(1, ChronoUnit.HOURS)) || !slot.getTherapist().isVerified()) {
            throw ApiException.conflict("That time is no longer available. Please pick another.");
        }
        if (fromCheckInId != null) {
            CheckIn ci = checkIns.findById(fromCheckInId).orElse(null);
            if (ci == null || !ci.getUser().getId().equals(patient.getId())) fromCheckInId = null;
        }
        slot.setBooked(true);

        Consultation c = new Consultation();
        c.setPatient(patient);
        c.setTherapist(slot.getTherapist());
        c.setSlot(slot);
        c.setOrganizationId(patient.getOrganization() == null ? null : patient.getOrganization().getId());
        c.setReason(reason);
        c.setShareHistory(shareHistory);
        c.setFromCheckInId(fromCheckInId);
        // Assumption: Jitsi Meet rooms need no account, which suits an MVP. Use a HIPAA/DPDP-ready
        // video provider with signed room tokens in production.
        byte[] b = new byte[12];
        RANDOM.nextBytes(b);
        c.setMeetingUrl("https://meet.jit.si/mindease-" + Base64.getUrlEncoder().withoutPadding().encodeToString(b));

        AllowanceStatus a = allowanceFor(patient);
        c.setCoveredByEmployer(useAllowance && a.remaining() > 0);
        consultations.save(c);
        if (c.isCoveredByEmployer()) ledger(patient, c, -1, a.coveredAmountInr());

        events.track("consultation_booked", patient, fromCheckInId != null ? "from_recommendation" : "direct");
        return c;
    }

    private static final Map<ConsultationStatus, Set<ConsultationStatus>> THERAPIST_MOVES = Map.of(
            ConsultationStatus.REQUESTED, EnumSet.of(ConsultationStatus.CONFIRMED, ConsultationStatus.CANCELLED),
            ConsultationStatus.CONFIRMED, EnumSet.of(ConsultationStatus.COMPLETED, ConsultationStatus.NO_SHOW, ConsultationStatus.CANCELLED));
    private static final Map<ConsultationStatus, Set<ConsultationStatus>> PATIENT_MOVES = Map.of(
            ConsultationStatus.REQUESTED, EnumSet.of(ConsultationStatus.CANCELLED),
            ConsultationStatus.CONFIRMED, EnumSet.of(ConsultationStatus.CANCELLED));

    @Transactional
    public Consultation changeStatus(User actor, long consultationId, ConsultationStatus to) {
        Consultation c = forParticipant(actor, consultationId);
        boolean isTherapist = actor.getRole() == Role.THERAPIST;
        Set<ConsultationStatus> allowed = (isTherapist ? THERAPIST_MOVES : PATIENT_MOVES).getOrDefault(c.getStatus(), Set.of());
        if (!allowed.contains(to)) throw ApiException.badRequest("A " + c.getStatus().name().toLowerCase() + " session can't be marked " + to.name().toLowerCase() + ".");
        if ((to == ConsultationStatus.COMPLETED || to == ConsultationStatus.NO_SHOW) && c.getSlot().getStartsAt().isAfter(Instant.now())) {
            throw ApiException.badRequest("You can mark a session completed only after it starts.");
        }
        c.setStatus(to);
        c.setUpdatedAt(Instant.now());
        if (to == ConsultationStatus.CANCELLED) {
            c.getSlot().setBooked(false);
            boolean early = Instant.now().isBefore(c.getSlot().getStartsAt().minus(FREE_CANCEL_HOURS, ChronoUnit.HOURS));
            if (c.isCoveredByEmployer() && (isTherapist || early)) {
                ledger(c.getPatient(), c, +1, -allowanceFor(c.getPatient()).coveredAmountInr());
            }
        }
        events.track("consultation_" + to.name().toLowerCase(), actor, "");
        return c;
    }

    @Transactional
    public Consultation addNote(User therapistUser, long consultationId, String content) {
        if (therapistUser.getRole() != Role.THERAPIST) throw ApiException.forbidden("Only the therapist can add session notes.");
        Consultation c = forParticipant(therapistUser, consultationId);
        SessionNote n = new SessionNote();
        n.setConsultation(c);
        n.setContent(content);
        c.getNotes().add(n);
        return consultations.save(c);
    }

    public List<Consultation> listFor(User u) {
        if (u.getRole() == Role.THERAPIST) {
            Therapist t = therapists.findByUserId(u.getId()).orElseThrow(() -> ApiException.notFound("Therapist profile"));
            return consultations.findByTherapistIdOrderByCreatedAtDesc(t.getId());
        }
        return consultations.findByPatientIdOrderByCreatedAtDesc(u.getId());
    }

    public Consultation forParticipant(User u, long id) {
        Consultation c = consultations.findById(id).orElseThrow(() -> ApiException.notFound("Session"));
        boolean patient = c.getPatient().getId().equals(u.getId());
        boolean therapist = u.getRole() == Role.THERAPIST && c.getTherapist().getUser().getId().equals(u.getId());
        if (!patient && !therapist) throw ApiException.notFound("Session");
        return c;
    }

    private void ledger(User u, Consultation c, int delta, int amountInr) {
        AllowanceEntry e = new AllowanceEntry();
        e.setUser(u);
        e.setOrganizationId(c.getOrganizationId());
        e.setDelta(delta);
        e.setConsultationId(c.getId());
        e.setAmountInr(amountInr);
        allowance.save(e);
    }

    static Instant startOfYear() {
        return LocalDate.now(ZoneOffset.UTC).withDayOfYear(1).atStartOfDay().toInstant(ZoneOffset.UTC);
    }
}
