package com.mindease.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Records every access to another person's health data. */
@Entity
@Table(name = "audit_log")
@Getter
@Setter
@NoArgsConstructor
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long actorId;
    private Long subjectUserId;

    @Column(length = 50)
    private String action;

    private Instant createdAt = Instant.now();

    public AuditLog(Long actorId, Long subjectUserId, String action) {
        this.actorId = actorId;
        this.subjectUserId = subjectUserId;
        this.action = action;
    }
}
