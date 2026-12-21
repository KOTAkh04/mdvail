package com.mindease.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Product analytics event. Never holds health data or free text. */
@Entity
@Table(name = "events", indexes = {@Index(columnList = "name"), @Index(columnList = "createdAt")})
@Getter
@Setter
@NoArgsConstructor
public class Event {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private Long organizationId;

    @Column(length = 50, nullable = false)
    private String name;

    @Column(name = "event_value", length = 100)
    private String value = "";

    private Instant createdAt = Instant.now();

    public Event(String name, Long userId, Long organizationId, String value) {
        this.name = name;
        this.userId = userId;
        this.organizationId = organizationId;
        this.value = value == null ? "" : value;
    }
}
