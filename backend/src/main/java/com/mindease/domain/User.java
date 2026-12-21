package com.mindease.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "users")
@Getter
@Setter
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String displayName;

    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    /** Null for therapists and platform admins. */
    @ManyToOne(fetch = FetchType.EAGER)
    private Organization organization;

    @Column(length = 2)
    private String country = "IN";

    private String preferredLanguage = "English";

    /** Version of the Terms + Privacy Policy the user accepted, and when. */
    private String termsVersion;
    private Instant termsAcceptedAt;
    /** Separate, explicit consent to process health data (required by DPDP Act 2023 style consent rules). */
    private Instant healthDataConsentAt;

    private Instant createdAt = Instant.now();
    private Instant lastActiveAt = Instant.now();
}
