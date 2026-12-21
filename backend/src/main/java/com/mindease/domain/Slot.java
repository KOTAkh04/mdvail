package com.mindease.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "slots", indexes = @Index(columnList = "startsAt"))
@Getter
@Setter
public class Slot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Therapist therapist;

    @Column(nullable = false)
    private Instant startsAt;

    private int durationMinutes = 50;

    private boolean booked;
}
