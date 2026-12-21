package com.mindease.service;

import com.mindease.config.AppProperties;
import com.mindease.domain.*;
import com.mindease.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.time.temporal.IsoFields;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Two kinds of numbers:
 *  - Organization stats for HR: anonymous aggregates only. Any figure built from fewer than
 *    mindease.min-group-size distinct people is withheld (k-anonymity), and crisis data is never shown.
 *  - Platform stats for the MindEase team: usage, funnel and outcomes (the proof-of-work numbers).
 */
@Service
@Transactional(readOnly = true)
public class StatsService {
    private final CheckInRepository checkIns;
    private final ConsultationRepository consultations;
    private final UserRepository users;
    private final EventRepository events;
    private final AllowanceRepository allowance;
    private final OrganizationRepository orgs;
    private final TherapistRepository therapists;
    private final int k;

    public StatsService(CheckInRepository checkIns, ConsultationRepository consultations, UserRepository users,
                        EventRepository events, AllowanceRepository allowance, OrganizationRepository orgs,
                        TherapistRepository therapists, AppProperties props) {
        this.checkIns = checkIns;
        this.consultations = consultations;
        this.users = users;
        this.events = events;
        this.allowance = allowance;
        this.orgs = orgs;
        this.therapists = therapists;
        this.k = Math.max(3, props.minGroupSize());
    }

    public Map<String, Object> organization(Organization org) {
        Instant since90 = Instant.now().minus(90, ChronoUnit.DAYS);
        Instant since30 = Instant.now().minus(30, ChronoUnit.DAYS);
        List<CheckIn> cis = checkIns.findByOrganizationIdAndCreatedAtAfter(org.getId(), since90);
        long members = users.countByOrganizationIdAndRole(org.getId(), Role.EMPLOYEE);
        Set<Long> active30 = cis.stream().filter(c -> c.getCreatedAt().isAfter(since30)).map(c -> c.getUser().getId()).collect(Collectors.toSet());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("organization", Map.of("name", org.getName(), "joinCode", org.getJoinCode(),
                "emailDomain", org.getEmailDomain() == null ? "" : org.getEmailDomain(),
                "sessionsPerMemberPerYear", org.getSessionsPerMemberPerYear(),
                "coveredAmountPerSessionInr", org.getCoveredAmountPerSessionInr()));
        out.put("minGroupSize", k);
        out.put("membersEnrolled", members);
        out.put("activeMembers30d", suppress(active30.size()));
        out.put("participationRate30dPct", active30.size() >= k && members > 0 ? round1(100.0 * active30.size() / members) : null);

        // Weekly wellbeing trend, only weeks with >= k distinct people.
        Map<String, List<CheckIn>> byWeek = new TreeMap<>(cis.stream().collect(Collectors.groupingBy(c -> {
            ZonedDateTime z = c.getCreatedAt().atZone(ZoneOffset.UTC);
            return "%d-W%02d".formatted(z.get(IsoFields.WEEK_BASED_YEAR), z.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
        })));
        List<Map<String, Object>> trend = new ArrayList<>();
        byWeek.forEach((week, list) -> {
            long people = list.stream().map(c -> c.getUser().getId()).distinct().count();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("week", week);
            row.put("avgWellbeing", people >= k ? round1(list.stream().mapToInt(CheckIn::getWellbeingIndex).average().orElse(0)) : null);
            row.put("people", people >= k ? people : null);
            trend.add(row);
        });
        out.put("weeklyWellbeing", trend);

        // Share of people (last 30 days) whose latest check-in was a positive PHQ-2 or GAD-2 screen.
        Map<Long, CheckIn> latest = new HashMap<>();
        cis.stream().filter(c -> c.getCreatedAt().isAfter(since30))
                .forEach(c -> latest.merge(c.getUser().getId(), c, (a, b) -> a.getCreatedAt().isAfter(b.getCreatedAt()) ? a : b));
        if (latest.size() >= k) {
            long pos = latest.values().stream().filter(c -> c.phqTotal() >= 3 || c.gadTotal() >= 3).count();
            out.put("positiveScreenPct30d", round1(100.0 * pos / latest.size()));
        } else {
            out.put("positiveScreenPct30d", null);
        }

        // Top themes, each shown only if >= k distinct people mentioned it.
        Map<String, Set<Long>> themePeople = new HashMap<>();
        for (CheckIn c : cis) for (String t : c.getThemes().split(",")) if (!t.isBlank()) themePeople.computeIfAbsent(t, x -> new HashSet<>()).add(c.getUser().getId());
        out.put("topThemes", themePeople.entrySet().stream().filter(e -> e.getValue().size() >= k)
                .sorted((a, b) -> b.getValue().size() - a.getValue().size()).limit(5)
                .map(e -> Map.of("theme", e.getKey(), "people", e.getValue().size())).toList());

        // Sessions and budget (counts are not health data, but still k-suppressed).
        List<Consultation> cons = consultations.findByOrganizationId(org.getId());
        long booked = cons.size();
        long completed = cons.stream().filter(c -> c.getStatus() == ConsultationStatus.COMPLETED).count();
        long peopleInTherapy = cons.stream().map(c -> c.getPatient().getId()).distinct().count();
        out.put("sessionsBooked", suppress(booked));
        out.put("sessionsCompleted", suppress(completed));
        out.put("peopleUsingTherapy", suppress(peopleInTherapy));
        long spent = allowance.sumAmountForOrgSince(org.getId(), BookingService.startOfYear());
        long budget = members * (long) org.getSessionsPerMemberPerYear() * org.getCoveredAmountPerSessionInr();
        out.put("allowanceSpentInrThisYear", spent);
        out.put("allowanceBudgetInrThisYear", budget);
        out.put("allowanceUtilizationPct", budget > 0 ? round1(100.0 * spent / budget) : null);
        return out;
    }

    public Map<String, Object> platform(int days) {
        Instant now = Instant.now();
        Instant since = now.minus(days, ChronoUnit.DAYS);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("windowDays", days);
        out.put("users", Map.of(
                "members", users.countByRole(Role.EMPLOYEE),
                "therapists", users.countByRole(Role.THERAPIST),
                "verifiedTherapists", therapists.findByVerifiedTrue().size(),
                "organizations", orgs.count(),
                "dau", events.countActiveUsersSince(now.minus(1, ChronoUnit.DAYS)),
                "wau", events.countActiveUsersSince(now.minus(7, ChronoUnit.DAYS)),
                "mau", events.countActiveUsersSince(now.minus(30, ChronoUnit.DAYS))));

        List<CheckIn> all = checkIns.findAll();
        Map<String, Long> recs = all.stream().filter(c -> c.getRecommendation() != null)
                .collect(Collectors.groupingBy(c -> c.getRecommendation().name(), TreeMap::new, Collectors.counting()));
        Map<String, Long> analyzers = all.stream().filter(c -> c.getCreatedAt().isAfter(since))
                .collect(Collectors.groupingBy(c -> String.valueOf(c.getAnalyzer()), TreeMap::new, Collectors.counting()));
        long checkInUsers = all.stream().map(c -> c.getUser().getId()).distinct().count();
        out.put("checkIns", Map.of(
                "total", all.size(),
                "inWindow", all.stream().filter(c -> c.getCreatedAt().isAfter(since)).count(),
                "peopleWhoCheckedIn", checkInUsers,
                "avgPerPerson", checkInUsers == 0 ? 0 : round1((double) all.size() / checkInUsers),
                "byRecommendation", recs,
                "byAnalyzerInWindow", analyzers));

        long therapyRecs = all.stream().filter(c -> c.getRecommendation() != null && c.getRecommendation() != RecommendationType.SELF_CARE).count();
        long fromRec = consultations.countByFromCheckInIdIsNotNull();
        Map<String, Object> funnel = new LinkedHashMap<>();
        funnel.put("therapyRecommendations", therapyRecs);
        funnel.put("bookingsTotal", events.countByName("consultation_booked"));
        funnel.put("bookingsFromRecommendation", fromRec);
        funnel.put("recommendationToBookingPct", therapyRecs == 0 ? null : round1(100.0 * fromRec / therapyRecs));
        Map<String, Long> byStatus = new TreeMap<>();
        for (ConsultationStatus s : ConsultationStatus.values()) byStatus.put(s.name(), consultations.countByStatus(s));
        funnel.put("sessionsByStatus", byStatus);
        out.put("funnel", funnel);

        out.put("safety", Map.of(
                "crisisEscalationsTotal", events.countByName("crisis_escalation"),
                "crisisEscalationsInWindow", events.countByNameAndCreatedAtAfter("crisis_escalation", since)));

        // Outcome: change in wellbeing index from each person's first to latest check-in (people with 2+).
        Map<Long, List<CheckIn>> byUser = all.stream().collect(Collectors.groupingBy(c -> c.getUser().getId()));
        List<Integer> deltas = byUser.values().stream().filter(l -> l.size() >= 2).map(l -> {
            l.sort(Comparator.comparing(CheckIn::getCreatedAt));
            return l.get(l.size() - 1).getWellbeingIndex() - l.get(0).getWellbeingIndex();
        }).toList();
        Map<String, Object> outcomes = new LinkedHashMap<>();
        outcomes.put("peopleWithTwoPlusCheckIns", deltas.size());
        outcomes.put("avgWellbeingChange", deltas.isEmpty() ? null : round1(deltas.stream().mapToInt(i -> i).average().orElse(0)));
        outcomes.put("improvedPct", deltas.isEmpty() ? null : round1(100.0 * deltas.stream().filter(d -> d > 0).count() / deltas.size()));
        out.put("outcomes", outcomes);

        // Daily series for charts.
        List<com.mindease.domain.Event> evs = events.findByCreatedAtAfter(now.minus(Math.min(days, 90), ChronoUnit.DAYS));
        Map<LocalDate, Map<String, Long>> daily = new TreeMap<>();
        Map<LocalDate, Set<Long>> activeDaily = new TreeMap<>();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        for (int i = Math.min(days, 90) - 1; i >= 0; i--) {
            daily.put(today.minusDays(i), new TreeMap<>());
            activeDaily.put(today.minusDays(i), new HashSet<>());
        }
        for (var e : evs) {
            LocalDate d = e.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate();
            if (!daily.containsKey(d)) continue;
            daily.get(d).merge(e.getName(), 1L, Long::sum);
            if (e.getUserId() != null && (e.getName().equals("checkin") || e.getName().equals("consultation_booked"))) activeDaily.get(d).add(e.getUserId());
        }
        out.put("daily", daily.entrySet().stream().map(e -> Map.of(
                "date", e.getKey().toString(),
                "checkIns", e.getValue().getOrDefault("checkin", 0L),
                "signups", e.getValue().getOrDefault("signup", 0L),
                "bookings", e.getValue().getOrDefault("consultation_booked", 0L),
                "activeUsers", (long) activeDaily.get(e.getKey()).size())).toList());
        return out;
    }

    /** Anonymous headline numbers, safe for a public landing page. */
    public Map<String, Object> publicSummary() {
        return Map.of(
                "organizations", orgs.count(),
                "members", users.countByRole(Role.EMPLOYEE),
                "checkIns", checkIns.count(),
                "sessionsCompleted", consultations.countByStatus(ConsultationStatus.COMPLETED),
                "verifiedTherapists", therapists.findByVerifiedTrue().size());
    }

    private Object suppress(long n) {
        return n >= k ? n : (n == 0 ? 0L : "<" + k);
    }

    private static double round1(double v) { return Math.round(v * 10) / 10.0; }
}
