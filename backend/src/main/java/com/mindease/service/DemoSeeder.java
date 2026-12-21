package com.mindease.service;

import com.mindease.config.AppProperties;
import com.mindease.domain.*;
import com.mindease.repo.*;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.UUID;

/**
 * Seeds FICTIONAL demo therapists and a demo organization so every flow works on a fresh install.
 * Turn off with MINDEASE_SEED_DEMO=false before going live, and onboard real licensed therapists.
 */
@Component
public class DemoSeeder implements ApplicationRunner {
    private final AppProperties props;
    private final TherapistRepository therapists;
    private final UserRepository users;
    private final SlotRepository slots;
    private final OrganizationRepository orgs;
    private final PasswordEncoder encoder;

    public DemoSeeder(AppProperties props, TherapistRepository therapists, UserRepository users, SlotRepository slots,
                      OrganizationRepository orgs, PasswordEncoder encoder) {
        this.props = props;
        this.therapists = therapists;
        this.users = users;
        this.slots = slots;
        this.orgs = orgs;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!props.seedDemoData() || therapists.count() > 0) return;

        if (orgs.findByJoinCodeIgnoreCase("DEMO2026").isEmpty()) {
            Organization org = new Organization();
            org.setName("Demo Organization");
            org.setJoinCode("DEMO2026");
            orgs.save(org);
        }

        String[][] demo = {
                {"Demo Therapist A (fictional)", "anxiety,stress,academics,sleep", "English,Hindi", "800"},
                {"Demo Therapist B (fictional)", "depression,grief,relationships", "English,Telugu", "1000"},
                {"Demo Therapist C (fictional)", "burnout,stress,trauma", "English,Tamil,Hindi", "1200"},
        };
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        for (int i = 0; i < demo.length; i++) {
            User u = new User();
            u.setEmail("demo-therapist-" + (i + 1) + "@mindease.local");
            u.setDisplayName(demo[i][0]);
            u.setPasswordHash(encoder.encode(UUID.randomUUID().toString()));
            u.setRole(Role.THERAPIST);
            users.save(u);
            Therapist t = new Therapist();
            t.setUser(u);
            t.setSpecialties(demo[i][1]);
            t.setLanguages(demo[i][2]);
            t.setFeeInr(Integer.parseInt(demo[i][3]));
            t.setBio("Fictional profile used to demonstrate booking. Not a real practitioner.");
            t.setLicenseNumber("DEMO");
            t.setVerified(true);
            therapists.save(t);
            for (int d = 1; d <= 10; d++) {
                for (int hour : new int[]{10, 14, 18}) {
                    Slot s = new Slot();
                    s.setTherapist(t);
                    s.setStartsAt(today.plusDays(d).atTime(hour, 0).atZone(ZoneId.of("Asia/Kolkata")).toInstant());
                    slots.save(s);
                }
            }
        }
    }
}
