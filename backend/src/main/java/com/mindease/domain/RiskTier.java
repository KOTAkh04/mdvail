package com.mindease.domain;

/** Ordered from least to most urgent. */
public enum RiskTier {
    LOW, MODERATE, HIGH, CRISIS;

    public RiskTier max(RiskTier other) {
        return other != null && other.ordinal() > ordinal() ? other : this;
    }
}
