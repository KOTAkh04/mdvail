package com.mindease.web;

import com.mindease.domain.*;
import com.mindease.service.RecommendationAgent;

import java.util.*;

/** Maps entities to JSON-friendly maps, deciding what each viewer may see. */
public final class Views {
    private Views() {}

    public static Map<String, Object> user(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("email", u.getEmail());
        m.put("displayName", u.getDisplayName());
        m.put("role", u.getRole().name());
        m.put("country", u.getCountry());
        m.put("preferredLanguage", u.getPreferredLanguage());
        m.put("organization", u.getOrganization() == null ? null : u.getOrganization().getName());
        m.put("termsVersion", u.getTermsVersion());
        m.put("healthDataConsent", u.getHealthDataConsentAt() != null);
        return m;
    }

    public static Map<String, Object> checkIn(CheckIn c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("createdAt", c.getCreatedAt().toString());
        m.put("mood", c.getMood());
        m.put("phqTotal", c.phqTotal());
        m.put("gadTotal", c.gadTotal());
        m.put("feelingsText", c.getFeelingsText());
        m.put("sentiment", c.getSentiment());
        m.put("wellbeingIndex", c.getWellbeingIndex());
        m.put("riskTier", c.getRiskTier().name());
        m.put("recommendation", c.getRecommendation().name());
        m.put("emotions", split(c.getEmotions()));
        m.put("themes", split(c.getThemes()));
        m.put("summary", c.getSummary());
        m.put("selfCareSteps", c.getSelfCarePlan() == null ? List.of() : List.of(c.getSelfCarePlan().split("\n")));
        m.put("analyzer", c.getAnalyzer());
        return m;
    }

    public static Map<String, Object> agentResult(RecommendationAgent.Result r) {
        Map<String, Object> m = new LinkedHashMap<>(checkIn(r.checkIn()));
        m.put("selfCareSteps", r.selfCareSteps());
        m.put("matches", r.matches().stream().map(x -> {
            Map<String, Object> t = therapist(x.therapist());
            t.put("matchReasons", x.reasons());
            t.put("nextSlot", x.nextSlot().toString());
            return t;
        }).toList());
        m.put("helplines", r.helplines());
        m.put("reasoning", r.reasoning());
        return m;
    }

    public static Map<String, Object> therapist(Therapist t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("name", t.getUser().getDisplayName());
        m.put("specialties", split(t.getSpecialties()));
        m.put("languages", split(t.getLanguages()));
        m.put("bio", t.getBio());
        m.put("feeInr", t.getFeeInr());
        m.put("verified", t.isVerified());
        return m;
    }

    public static Map<String, Object> slot(Slot s) {
        return Map.of("id", s.getId(), "startsAt", s.getStartsAt().toString(), "durationMinutes", s.getDurationMinutes(), "booked", s.isBooked());
    }

    public static Map<String, Object> consultation(Consultation c, User viewer) {
        boolean therapistView = viewer.getRole() == Role.THERAPIST;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("status", c.getStatus().name());
        m.put("startsAt", c.getSlot().getStartsAt().toString());
        m.put("durationMinutes", c.getSlot().getDurationMinutes());
        m.put("therapist", Map.of("id", c.getTherapist().getId(), "name", c.getTherapist().getUser().getDisplayName()));
        m.put("patient", therapistView ? Map.of("id", c.getPatient().getId(), "name", c.getPatient().getDisplayName()) : null);
        m.put("reason", c.getReason());
        m.put("shareHistory", c.isShareHistory());
        m.put("coveredByEmployer", c.isCoveredByEmployer());
        m.put("fromRecommendation", c.getFromCheckInId() != null);
        m.put("meetingUrl", c.getStatus() == ConsultationStatus.CONFIRMED ? c.getMeetingUrl() : null);
        m.put("notes", c.getNotes().stream().map(n -> Map.of("content", n.getContent(), "createdAt", n.getCreatedAt().toString())).toList());
        m.put("createdAt", c.getCreatedAt().toString());
        return m;
    }

    public static Map<String, Object> record(HealthRecord r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("kind", r.getKind());
        m.put("title", r.getTitle());
        m.put("details", r.getDetails());
        m.put("createdAt", r.getCreatedAt().toString());
        return m;
    }

    static List<String> split(String s) {
        if (s == null || s.isBlank()) return List.of();
        return Arrays.stream(s.split(",")).map(String::trim).filter(x -> !x.isEmpty()).toList();
    }
}
