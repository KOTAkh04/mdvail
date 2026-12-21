package com.mindease.domain;

import com.mindease.security.EncryptedStringConverter;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * One wellbeing check-in and the agent's analysis of it.
 * Free text and the AI summary are encrypted at rest.
 */
@Entity
@Table(name = "check_ins", indexes = {@Index(columnList = "user_id"), @Index(columnList = "createdAt")})
@Getter
@Setter
public class CheckIn {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private User user;

    /** Denormalized for org-level aggregate queries. */
    private Long organizationId;

    /** 1 (very low) .. 10 (great). */
    private int mood;

    /** PHQ-2 item scores, 0..3 each. */
    private int phq1;
    private int phq2;
    /** GAD-2 item scores, 0..3 each. */
    private int gad1;
    private int gad2;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(length = 8000)
    private String feelingsText;

    // ---- analysis ----
    /** -1.0 (very negative) .. 1.0 (very positive). */
    private double sentiment;

    /** 0..100, higher is better. Combines mood, screeners and sentiment. */
    private int wellbeingIndex;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private RiskTier riskTier;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private RecommendationType recommendation;

    /** Comma-separated labels, e.g. "anxious,tired". */
    private String emotions = "";

    /** Comma-separated themes, e.g. "work,sleep". Used for therapist matching and anonymous org stats. */
    private String themes = "";

    @Convert(converter = EncryptedStringConverter.class)
    @Column(length = 8000)
    private String summary;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(length = 8000)
    private String selfCarePlan;

    /** "claude" or "rules". */
    private String analyzer;

    private Instant createdAt = Instant.now();

    public int phqTotal() { return phq1 + phq2; }
    public int gadTotal() { return gad1 + gad2; }
}
