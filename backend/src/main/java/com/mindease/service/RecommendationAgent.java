package com.mindease.service;

import com.mindease.ai.CheckInInput;
import com.mindease.ai.RuleBasedAnalyzer;
import com.mindease.ai.SafetyScreen;
import com.mindease.ai.TextAnalysis;
import com.mindease.ai.TextAnalyzer;
import com.mindease.domain.*;
import com.mindease.repo.CheckInRepository;
import com.mindease.repo.SlotRepository;
import com.mindease.repo.TherapistRepository;
import com.mindease.web.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * The therapy recommendation agent. For each check-in it:
 *  1. runs the deterministic safety screen,
 *  2. gathers context (the person's recent check-ins),
 *  3. analyzes the text (Claude, falling back to the offline analyzer),
 *  4. scores wellbeing and risk from mood + PHQ-2 + GAD-2 + sentiment + trend,
 *  5. decides an action (self-care, suggest or recommend therapy, urgent help),
 *  6. matches therapists by specialty, language and availability.
 *
 * Scoring thresholds follow published PHQ-2 / GAD-2 cut-offs (total >= 3 is a positive screen).
 * They are screening aids, not diagnoses, and should be reviewed by a clinician before launch.
 */
@Service
public class RecommendationAgent {
    private static final Logger log = LoggerFactory.getLogger(RecommendationAgent.class);
    static final int MAX_CHECKINS_PER_DAY = 10;

    public record TherapistMatch(Therapist therapist, int score, List<String> reasons, Instant nextSlot) {}

    public record Result(CheckIn checkIn, List<String> selfCareSteps, List<TherapistMatch> matches,
                         List<SafetyScreen.Helpline> helplines, List<String> reasoning) {}

    private final SafetyScreen safety;
    private final TextAnalyzer analyzer;
    private final RuleBasedAnalyzer fallback;
    private final CheckInRepository checkIns;
    private final TherapistRepository therapists;
    private final SlotRepository slots;
    private final EventService events;

    public RecommendationAgent(SafetyScreen safety, TextAnalyzer analyzer, RuleBasedAnalyzer fallback,
                               CheckInRepository checkIns, TherapistRepository therapists, SlotRepository slots,
                               EventService events) {
        this.safety = safety;
        this.analyzer = analyzer;
        this.fallback = fallback;
        this.checkIns = checkIns;
        this.therapists = therapists;
        this.slots = slots;
        this.events = events;
    }

    @Transactional
    public Result process(User user, CheckInInput in) {
        if (checkIns.countByUserIdAndCreatedAtAfter(user.getId(), Instant.now().minus(1, ChronoUnit.DAYS)) >= MAX_CHECKINS_PER_DAY) {
            throw ApiException.tooMany("You've checked in a lot today. Take a break and come back tomorrow, or book a session if you need to talk to someone.");
        }
        List<String> reasoning = new ArrayList<>();

        // 1. Safety first, independent of the AI.
        boolean crisisByScreen = safety.isCrisis(in.feelingsText());
        if (crisisByScreen) reasoning.add("Safety screen found words that suggest the person may be at risk.");

        // 2. Context.
        List<CheckIn> recent = checkIns.findTop5ByUserIdOrderByCreatedAtDesc(user.getId());
        List<String> history = recent.stream()
                .map(c -> "%s: mood %d/10, PHQ-2 %d, GAD-2 %d, %s".formatted(
                        c.getCreatedAt().truncatedTo(ChronoUnit.DAYS), c.getMood(), c.phqTotal(), c.gadTotal(),
                        c.getSummary() == null ? "" : c.getSummary()))
                .toList();

        // 3. Analysis, with fallback so the person always gets a response.
        TextAnalysis a;
        String analyzerName;
        try {
            a = analyzer.analyze(in, history);
            analyzerName = analyzer.name();
        } catch (Exception e) {
            log.warn("Analyzer '{}' failed, using rule-based fallback: {}", analyzer.name(), e.toString());
            a = fallback.analyze(in, history);
            analyzerName = fallback.name();
        }

        // 4. Scores.
        double sentiment = clamp(a.sentiment(), -1, 1);
        int index = wellbeingIndex(in, sentiment);
        RiskTier tier = baseTier(in, index);
        reasoning.add("PHQ-2 total %d, GAD-2 total %d, mood %d/10, sentiment %.2f, wellbeing index %d."
                .formatted(in.phqTotal(), in.gadTotal(), in.mood(), sentiment, index));

        // Trend: persistent distress or a sharp drop raises the tier.
        long recentDistress = recent.stream().limit(2).filter(c -> c.getRiskTier() != null && c.getRiskTier().ordinal() >= RiskTier.MODERATE.ordinal()).count();
        if (tier == RiskTier.MODERATE && recentDistress == 2) {
            tier = RiskTier.HIGH;
            reasoning.add("Distress has shown up in three check-ins in a row, so a session is recommended.");
        }
        OptionalDouble prevAvg = recent.stream().limit(3).mapToInt(CheckIn::getWellbeingIndex).average();
        if (prevAvg.isPresent() && prevAvg.getAsDouble() - index >= 20 && tier == RiskTier.LOW) {
            tier = RiskTier.MODERATE;
            reasoning.add("Wellbeing dropped sharply compared with recent check-ins.");
        }
        if (crisisByScreen || a.crisisSignal()) {
            if (!crisisByScreen) reasoning.add("The analysis found signs the person may be at risk.");
            tier = RiskTier.CRISIS;
        }

        // 5. Decide.
        RecommendationType rec = switch (tier) {
            case LOW -> RecommendationType.SELF_CARE;
            case MODERATE -> RecommendationType.SUGGEST_THERAPY;
            case HIGH -> RecommendationType.RECOMMEND_THERAPY;
            case CRISIS -> RecommendationType.URGENT_HELP;
        };

        CheckIn c = new CheckIn();
        c.setUser(user);
        c.setOrganizationId(user.getOrganization() == null ? null : user.getOrganization().getId());
        c.setMood(in.mood());
        c.setPhq1(in.phq1());
        c.setPhq2(in.phq2());
        c.setGad1(in.gad1());
        c.setGad2(in.gad2());
        c.setFeelingsText(in.feelingsText());
        c.setSentiment(sentiment);
        c.setWellbeingIndex(index);
        c.setRiskTier(tier);
        c.setRecommendation(rec);
        c.setEmotions(join(a.emotions()));
        c.setThemes(join(a.themes()));
        c.setAnalyzer(analyzerName);
        List<String> steps = a.selfCareSteps() == null ? List.of() : a.selfCareSteps().stream().limit(3).toList();
        if (tier == RiskTier.CRISIS) {
            // Fixed, reviewed wording for crisis; the model's text is not used here.
            c.setSummary("Thank you for being honest about how you feel. What you shared matters, and you deserve support from a real person right now. Please contact one of the helplines below or someone you trust. You don't have to go through this alone.");
            steps = List.of("Call a helpline below now, or go to the nearest hospital if you might act on these thoughts.",
                    "Stay with or call someone you trust and tell them how you feel.",
                    "Book a priority session with a therapist below.");
        } else {
            c.setSummary(a.summary());
        }
        c.setSelfCarePlan(String.join("\n", steps));
        checkIns.save(c);

        // 6. Match therapists (always offered; ranked higher when therapy is recommended).
        List<TherapistMatch> matches = match(user, a.specialties(), tier);

        events.track("checkin", user, analyzerName);
        events.track("recommendation", user, rec.name());
        if (tier == RiskTier.CRISIS) events.track("crisis_escalation", user, crisisByScreen ? "screen" : "ai");

        return new Result(c, steps, matches,
                tier.ordinal() >= RiskTier.HIGH.ordinal() ? safety.helplines(user.getCountry()) : List.of(),
                reasoning);
    }

    /** 0..100: 40% mood, 30% screeners (inverted), 30% sentiment. */
    static int wellbeingIndex(CheckInInput in, double sentiment) {
        double mood = (in.mood() - 1) / 9.0;
        double screen = 1 - (in.phqTotal() + in.gadTotal()) / 12.0;
        double sent = (sentiment + 1) / 2.0;
        return (int) Math.round(100 * (0.4 * mood + 0.3 * screen + 0.3 * sent));
    }

    static RiskTier baseTier(CheckInInput in, int index) {
        if (in.phqTotal() >= 5 || in.gadTotal() >= 5 || (in.phqTotal() >= 3 && in.gadTotal() >= 3 && in.mood() <= 3) || index < 30) {
            return RiskTier.HIGH;
        }
        if (in.phqTotal() >= 3 || in.gadTotal() >= 3 || index < 50) return RiskTier.MODERATE;
        return RiskTier.LOW;
    }

    List<TherapistMatch> match(User user, List<String> wanted, RiskTier tier) {
        Set<String> want = new HashSet<>(wanted == null ? List.of() : wanted);
        Instant now = Instant.now();
        List<TherapistMatch> out = new ArrayList<>();
        for (Therapist t : therapists.findByVerifiedTrue()) {
            List<Slot> free = slots.findByTherapistIdAndBookedFalseAndStartsAtAfterOrderByStartsAt(t.getId(), now.plus(1, ChronoUnit.HOURS));
            if (free.isEmpty()) continue;
            int score = 0;
            List<String> reasons = new ArrayList<>();
            List<String> overlap = Arrays.stream(t.getSpecialties().split(",")).filter(want::contains).toList();
            if (!overlap.isEmpty()) {
                score += 3 * overlap.size();
                reasons.add("Works with " + String.join(", ", overlap));
            }
            if (t.getLanguages().toLowerCase(Locale.ROOT).contains(user.getPreferredLanguage().toLowerCase(Locale.ROOT))) {
                score += 2;
                reasons.add("Speaks " + user.getPreferredLanguage());
            }
            Instant next = free.get(0).getStartsAt();
            if (next.isBefore(now.plus(3, ChronoUnit.DAYS))) {
                score += tier.ordinal() >= RiskTier.HIGH.ordinal() ? 3 : 1;
                reasons.add("Available within 3 days");
            }
            out.add(new TherapistMatch(t, score, reasons, next));
        }
        out.sort(Comparator.comparingInt(TherapistMatch::score).reversed().thenComparing(TherapistMatch::nextSlot));
        return out.stream().limit(3).toList();
    }

    private static String join(List<String> xs) {
        return xs == null ? "" : String.join(",", xs.stream().limit(3).map(s -> s.toLowerCase(Locale.ROOT).trim()).toList());
    }

    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
}
