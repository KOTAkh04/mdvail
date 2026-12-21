package com.mindease.service;

import com.mindease.ai.CheckInInput;
import com.mindease.domain.RiskTier;

/** Exposes package-private scoring functions to tests. */
public final class RecommendationAgentTestAccess {
    private RecommendationAgentTestAccess() {}
    public static RiskTier tier(CheckInInput in, int index) { return RecommendationAgent.baseTier(in, index); }
    public static int index(CheckInInput in, double sentiment) { return RecommendationAgent.wellbeingIndex(in, sentiment); }
}
