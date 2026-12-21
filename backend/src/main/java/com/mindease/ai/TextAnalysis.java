package com.mindease.ai;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

/** What an analyzer extracts from a check-in. Also the structured-output schema for Claude. */
public record TextAnalysis(
        @JsonPropertyDescription("Overall sentiment of the person's words from -1.0 (very negative) to 1.0 (very positive).")
        double sentiment,
        @JsonPropertyDescription("Up to 3 short lowercase emotion labels, e.g. anxious, sad, overwhelmed, hopeful.")
        List<String> emotions,
        @JsonPropertyDescription("Up to 3 life areas involved, chosen from: work, academics, relationships, family, sleep, health, finances, grief, trauma, loneliness, self-esteem, other.")
        List<String> themes,
        @JsonPropertyDescription("Therapist specialties that fit, chosen from: anxiety, depression, stress, burnout, relationships, grief, trauma, sleep, academics.")
        List<String> specialties,
        @JsonPropertyDescription("True if there is ANY sign of suicidal thoughts, self-harm, harm to others, abuse, or immediate danger.")
        boolean crisisSignal,
        @JsonPropertyDescription("Two or three warm, plain sentences to the person reflecting what they shared. No diagnosis.")
        String summary,
        @JsonPropertyDescription("Two or three small, concrete, evidence-informed self-care steps suited to what they shared.")
        List<String> selfCareSteps
) {}
