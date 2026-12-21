package com.mindease.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** Ledger of employer-funded session credits: -1 when a covered session is booked, +1 on refund. */
@Entity
@Table(name = "allowance_ledger", indexes = @Index(columnList = "user_id"))
@Getter
@Setter
public class AllowanceEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Null after the employee deletes their account; the entry stays for the employer's budget totals. */
    @ManyToOne(fetch = FetchType.LAZY)
    private User user;

    private Long organizationId;

    private int delta;

    private Long consultationId;

    private int amountInr;

    private Instant createdAt = Instant.now();
}
