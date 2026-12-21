package com.mindease.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** A company or college that offers MindEase to its people as a wellness benefit. */
@Entity
@Table(name = "organizations")
@Getter
@Setter
public class Organization {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    /** Code employees enter to join. */
    @Column(nullable = false, unique = true, length = 16)
    private String joinCode;

    /** Optional: only emails on this domain may join (e.g. "acme.com"). */
    private String emailDomain;

    /** Therapy sessions each member gets per year from the employer's allowance. */
    private int sessionsPerMemberPerYear = 6;

    /** What the employer pays per covered session, in INR (for budget reporting). */
    private int coveredAmountPerSessionInr = 1000;

    private Instant createdAt = Instant.now();
}
