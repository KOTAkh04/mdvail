package com.mindease.domain;

import com.mindease.security.EncryptedStringConverter;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "consultations")
@Getter
@Setter
public class Consultation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private User patient;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Therapist therapist;

    /** Many-to-one: a slot freed by a cancellation can be booked again. */
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Slot slot;

    /** Denormalized for org-level aggregate queries. */
    private Long organizationId;

    @Enumerated(EnumType.STRING)
    @Column(length = 12)
    private ConsultationStatus status = ConsultationStatus.REQUESTED;

    /** True when the session is paid from the employer allowance. */
    private boolean coveredByEmployer;

    /** Patient chose to share check-ins and health records with this therapist. */
    private boolean shareHistory;

    /** The check-in whose recommendation led to this booking, if any. */
    private Long fromCheckInId;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(length = 4000)
    private String reason;

    private String meetingUrl;

    @OneToMany(mappedBy = "consultation", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<SessionNote> notes = new ArrayList<>();

    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();
}
