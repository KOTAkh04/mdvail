package com.mindease.ai;

import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Offline analyzer: a small sentiment lexicon plus keyword-based themes.
 * Used when no AI key is configured and as the fallback when the AI call fails.
 */
@Component
public class RuleBasedAnalyzer implements TextAnalyzer {

    private static final Map<String, Double> LEXICON = new HashMap<>();
    static {
        for (String w : "happy,good,great,calm,relaxed,grateful,hopeful,better,proud,excited,peaceful,okay,fine,motivated,rested,content,loved,supported".split(","))
            LEXICON.put(w, 1.0);
        for (String w : "sad,down,low,tired,exhausted,stressed,anxious,worried,nervous,scared,afraid,angry,frustrated,lonely,alone,overwhelmed,hopeless,worthless,empty,numb,depressed,panic,crying,cry,hate,pressure,burnout,burned,drained,stuck,lost,hurt,guilty,ashamed,insomnia".split(","))
            LEXICON.put(w, -1.0);
    }
    private static final Set<String> NEGATORS = Set.of("not", "no", "never", "don't", "dont", "can't", "cant", "isn't", "wasn't");

    private static final Map<String, List<String>> EMOTIONS = new LinkedHashMap<>();
    private static final Map<String, List<String>> THEMES = new LinkedHashMap<>();
    static {
        EMOTIONS.put("anxious", List.of("anxious", "anxiety", "nervous", "panic", "worried", "worry", "overthinking", "scared"));
        EMOTIONS.put("sad", List.of("sad", "down", "crying", "depressed", "empty", "hopeless", "low"));
        EMOTIONS.put("stressed", List.of("stress", "stressed", "pressure", "overwhelmed", "deadline"));
        EMOTIONS.put("lonely", List.of("lonely", "alone", "isolated"));
        EMOTIONS.put("angry", List.of("angry", "furious", "frustrated", "irritated"));
        EMOTIONS.put("exhausted", List.of("tired", "exhausted", "drained", "burnout", "burned out"));
        THEMES.put("work", List.of("work", "job", "boss", "manager", "office", "deadline", "meeting", "colleague", "appraisal"));
        THEMES.put("academics", List.of("exam", "study", "college", "marks", "grades", "assignment", "semester", "placement"));
        THEMES.put("relationships", List.of("partner", "boyfriend", "girlfriend", "husband", "wife", "breakup", "friend"));
        THEMES.put("family", List.of("family", "parents", "mother", "father", "mom", "dad", "home"));
        THEMES.put("sleep", List.of("sleep", "insomnia", "can't sleep", "awake", "nightmare"));
        THEMES.put("finances", List.of("money", "loan", "debt", "salary", "rent", "emi"));
        THEMES.put("grief", List.of("died", "death", "passed away", "loss", "funeral"));
        THEMES.put("loneliness", List.of("lonely", "alone", "isolated", "no friends"));
    }
    private static final Map<String, String> THEME_TO_SPECIALTY = Map.of(
            "work", "burnout", "academics", "academics", "relationships", "relationships", "family", "relationships",
            "sleep", "sleep", "grief", "grief", "loneliness", "depression", "finances", "stress");

    private static final Map<String, String> SELF_CARE = new LinkedHashMap<>();
    static {
        SELF_CARE.put("anxious", "When worry spikes, try slow breathing for two minutes: in for 4, hold for 4, out for 6.");
        SELF_CARE.put("sad", "Pick one small thing that usually lifts you a little, like a short walk outside or messaging someone you trust.");
        SELF_CARE.put("stressed", "Write down everything on your mind, then circle just one thing to do next and let the rest wait.");
        SELF_CARE.put("lonely", "Reach out to one person today, even with a short message. Connection helps more than it seems.");
        SELF_CARE.put("angry", "Step away for ten minutes and move your body before responding to what upset you.");
        SELF_CARE.put("exhausted", "Protect your rest tonight: a steady bedtime, screens off 30 minutes before, and no work after a set hour.");
    }

    @Override
    public String name() { return "rules"; }

    @Override
    public TextAnalysis analyze(CheckInInput input, List<String> history) {
        String text = input.feelingsText() == null ? "" : input.feelingsText().toLowerCase(Locale.ROOT);
        String[] tokens = text.split("[^a-z']+");
        double score = 0;
        int hits = 0;
        for (int i = 0; i < tokens.length; i++) {
            Double v = LEXICON.get(tokens[i]);
            if (v == null) continue;
            boolean negated = (i > 0 && NEGATORS.contains(tokens[i - 1])) || (i > 1 && NEGATORS.contains(tokens[i - 2]));
            score += negated ? -v : v;
            hits++;
        }
        // Blend text sentiment with the mood slider so short or empty text still gives a signal.
        double textSentiment = hits == 0 ? 0 : Math.max(-1, Math.min(1, score / hits));
        double moodSentiment = (input.mood() - 5.5) / 4.5;
        double sentiment = hits == 0 ? moodSentiment : 0.6 * textSentiment + 0.4 * moodSentiment;

        List<String> emotions = match(text, EMOTIONS, 3);
        List<String> themes = match(text, THEMES, 3);
        Set<String> specialties = new LinkedHashSet<>();
        if (input.gadTotal() >= 3 || emotions.contains("anxious")) specialties.add("anxiety");
        if (input.phqTotal() >= 3 || emotions.contains("sad")) specialties.add("depression");
        if (emotions.contains("stressed")) specialties.add("stress");
        for (String t : themes) if (THEME_TO_SPECIALTY.containsKey(t)) specialties.add(THEME_TO_SPECIALTY.get(t));

        List<String> steps = new ArrayList<>();
        for (String e : emotions) if (SELF_CARE.containsKey(e)) steps.add(SELF_CARE.get(e));
        if (steps.isEmpty()) steps.add("Take five minutes today to notice how you feel without judging it, and jot down one thing that went okay.");
        if (steps.size() < 2) steps.add("Keep a regular sleep and meal routine this week; small routines steady the mind.");

        String summary = emotions.isEmpty()
                ? "Thanks for checking in. Noticing how you feel, even on ordinary days, is a good habit."
                : "Thanks for sharing this. It sounds like you've been feeling " + String.join(" and ", emotions)
                  + (themes.isEmpty() ? "" : ", with " + String.join(" and ", themes) + " on your mind") + ". That's a lot to carry.";

        return new TextAnalysis(round(sentiment), emotions, themes, List.copyOf(specialties), false, summary,
                steps.subList(0, Math.min(3, steps.size())));
    }

    private static List<String> match(String text, Map<String, List<String>> dict, int max) {
        List<String> out = new ArrayList<>();
        for (var e : dict.entrySet()) {
            if (e.getValue().stream().anyMatch(text::contains)) out.add(e.getKey());
            if (out.size() == max) break;
        }
        return out;
    }

    private static double round(double v) { return Math.round(v * 100) / 100.0; }
}
