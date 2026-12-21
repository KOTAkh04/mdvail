package com.mindease.domain;

public enum Role {
    /** An employee or student of a member organization. */
    EMPLOYEE,
    /** A licensed therapist offering sessions. */
    THERAPIST,
    /** HR / wellbeing lead of an organization. Sees only anonymous aggregates. */
    ORG_ADMIN,
    /** MindEase operator: verifies therapists, sees platform-wide stats. */
    PLATFORM_ADMIN
}
