package com.mindease.domain;

public enum RecommendationType {
    /** Self-care plan only. */
    SELF_CARE,
    /** Self-care plus a gentle suggestion to talk to a therapist. */
    SUGGEST_THERAPY,
    /** A therapist session is strongly recommended. */
    RECOMMEND_THERAPY,
    /** Immediate human help: helplines first, then a priority session. */
    URGENT_HELP
}
