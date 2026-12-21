package com.mindease.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "therapists")
@Getter
@Setter
public class Therapist {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.EAGER)
    private User user;

    /** Comma-separated, lower case: anxiety,depression,stress,burnout,relationships,grief,trauma,sleep,academics */
    private String specialties = "";

    /** Comma-separated, e.g. "English,Hindi,Telugu". */
    private String languages = "English";

    @Column(length = 2000)
    private String bio = "";

    private String licenseNumber = "";

    private int feeInr;

    /** Hidden from employees until a platform admin checks the license. */
    private boolean verified;
}
