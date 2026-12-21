package com.mindease.service;

import com.mindease.config.AppProperties;
import com.mindease.domain.Organization;
import com.mindease.domain.Role;
import com.mindease.domain.Therapist;
import com.mindease.domain.User;
import com.mindease.repo.OrganizationRepository;
import com.mindease.repo.TherapistRepository;
import com.mindease.repo.UserRepository;
import com.mindease.web.ApiException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Locale;

@Service
public class AuthService {

    public record Consent(boolean acceptTerms, boolean confirmAdult, boolean consentHealthData) {}

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository users;
    private final OrganizationRepository orgs;
    private final TherapistRepository therapists;
    private final PasswordEncoder encoder;
    private final AppProperties props;
    private final EventService events;

    public AuthService(UserRepository users, OrganizationRepository orgs, TherapistRepository therapists,
                       PasswordEncoder encoder, AppProperties props, EventService events) {
        this.users = users;
        this.orgs = orgs;
        this.therapists = therapists;
        this.encoder = encoder;
        this.props = props;
        this.events = events;
    }

    /** Employee joins an organization with its join code. */
    @Transactional
    public User registerEmployee(String email, String password, String name, String joinCode, String language, Consent consent) {
        requireConsent(consent, true);
        Organization org = orgs.findByJoinCodeIgnoreCase(joinCode.trim())
                .orElseThrow(() -> ApiException.badRequest("That organization code isn't valid. Ask your HR team for it."));
        String normalized = normalize(email);
        if (org.getEmailDomain() != null && !org.getEmailDomain().isBlank()
                && !normalized.endsWith("@" + org.getEmailDomain().toLowerCase(Locale.ROOT))) {
            throw ApiException.badRequest("Please use your " + org.getEmailDomain() + " email address.");
        }
        User u = newUser(normalized, password, name, Role.EMPLOYEE, consent);
        u.setOrganization(org);
        if (language != null && !language.isBlank()) u.setPreferredLanguage(language);
        users.save(u);
        events.track("signup", u, "employee");
        return u;
    }

    /** HR lead creates their organization and becomes its ORG_ADMIN. */
    @Transactional
    public User registerOrganization(String email, String password, String name, String orgName, String emailDomain,
                                     int sessionsPerMember, int coveredAmountInr, Consent consent) {
        requireConsent(consent, false);
        Organization org = new Organization();
        org.setName(orgName.trim());
        org.setEmailDomain(emailDomain == null || emailDomain.isBlank() ? null : emailDomain.trim().toLowerCase(Locale.ROOT).replaceFirst("^@", ""));
        org.setSessionsPerMemberPerYear(Math.max(0, Math.min(sessionsPerMember, 52)));
        org.setCoveredAmountPerSessionInr(Math.max(0, coveredAmountInr));
        org.setJoinCode(newJoinCode());
        orgs.save(org);
        User u = newUser(normalize(email), password, name, Role.ORG_ADMIN, consent);
        u.setOrganization(org);
        users.save(u);
        events.track("org_created", u, "");
        return u;
    }

    /** Therapist applies; hidden until a platform admin verifies the license. */
    @Transactional
    public User registerTherapist(String email, String password, String name, String specialties, String languages,
                                  String bio, String licenseNumber, int feeInr, Consent consent) {
        requireConsent(consent, false);
        if (licenseNumber == null || licenseNumber.isBlank()) throw ApiException.badRequest("A license or registration number is required.");
        User u = newUser(normalize(email), password, name, Role.THERAPIST, consent);
        users.save(u);
        Therapist t = new Therapist();
        t.setUser(u);
        t.setSpecialties(specialties == null ? "" : specialties.toLowerCase(Locale.ROOT).replace(" ", ""));
        t.setLanguages(languages == null || languages.isBlank() ? "English" : languages);
        t.setBio(bio == null ? "" : bio);
        t.setLicenseNumber(licenseNumber.trim());
        t.setFeeInr(Math.max(0, feeInr));
        therapists.save(t);
        events.track("signup", u, "therapist");
        return u;
    }

    public User login(String email, String password) {
        User u = users.findByEmailIgnoreCase(normalize(email)).orElse(null);
        if (u == null || !encoder.matches(password, u.getPasswordHash())) {
            throw new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "Wrong email or password.");
        }
        events.track("login", u, "");
        return u;
    }

    private User newUser(String email, String password, String name, Role role, Consent consent) {
        if (users.findByEmailIgnoreCase(email).isPresent()) throw ApiException.conflict("An account with this email already exists.");
        User u = new User();
        u.setEmail(email);
        u.setDisplayName(name.trim());
        u.setPasswordHash(encoder.encode(password));
        boolean admin = props.platformAdminEmails() != null && props.platformAdminEmails().stream().anyMatch(email::equalsIgnoreCase);
        u.setRole(admin ? Role.PLATFORM_ADMIN : role);
        u.setTermsVersion(Legal.TERMS_VERSION);
        u.setTermsAcceptedAt(Instant.now());
        if (consent.consentHealthData()) u.setHealthDataConsentAt(Instant.now());
        return u;
    }

    private static void requireConsent(Consent c, boolean healthData) {
        if (c == null || !c.acceptTerms()) throw ApiException.badRequest("Please accept the Terms of Service and Privacy Policy.");
        if (!c.confirmAdult()) throw ApiException.badRequest("MindEase is only for people aged " + Legal.MIN_AGE + " or older.");
        if (healthData && !c.consentHealthData()) throw ApiException.badRequest("Please consent to processing of your wellbeing data so we can analyze your check-ins.");
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String newJoinCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder(8);
            for (int i = 0; i < 8; i++) sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            code = sb.toString();
        } while (orgs.existsByJoinCode(code));
        return code;
    }
}
