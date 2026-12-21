package com.mindease.domain;

import com.mindease.security.EncryptedStringConverter;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** Medical history entry owned by the employee: condition, medication, allergy, past therapy. */
@Entity
@Table(name = "health_records")
@Getter
@Setter
public class HealthRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private User user;

    /** condition | medication | allergy | therapy | other */
    @Column(length = 20, nullable = false)
    private String kind;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(length = 2000, nullable = false)
    private String title;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(length = 8000)
    private String details;

    private Instant createdAt = Instant.now();
}
