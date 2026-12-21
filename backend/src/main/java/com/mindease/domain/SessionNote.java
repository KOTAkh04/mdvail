package com.mindease.domain;

import com.mindease.security.EncryptedStringConverter;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** Clinical note written by the therapist after a session. */
@Entity
@Table(name = "session_notes")
@Getter
@Setter
public class SessionNote {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Consultation consultation;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(length = 16000, nullable = false)
    private String content;

    private Instant createdAt = Instant.now();
}
