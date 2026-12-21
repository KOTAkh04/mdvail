package com.mindease.web;

import com.mindease.domain.User;
import com.mindease.security.CurrentUser;
import com.mindease.security.TokenService;
import com.mindease.service.AuthService;
import com.mindease.service.AuthService.Consent;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final AuthService auth;
    private final TokenService tokens;
    private final CurrentUser current;
    private final com.mindease.security.LoginThrottle throttle;

    public AuthController(AuthService auth, TokenService tokens, CurrentUser current, com.mindease.security.LoginThrottle throttle) {
        this.auth = auth;
        this.tokens = tokens;
        this.current = current;
        this.throttle = throttle;
    }

    public record ConsentIn(boolean acceptTerms, boolean confirmAdult, boolean consentHealthData) {
        Consent toConsent() { return new Consent(acceptTerms, confirmAdult, consentHealthData); }
    }

    public record EmployeeIn(@Email @NotBlank String email, @Size(min = 8, max = 100) String password,
                             @NotBlank @Size(max = 80) String displayName, @NotBlank String joinCode,
                             String preferredLanguage, @NotNull ConsentIn consent) {}

    public record OrgIn(@Email @NotBlank String email, @Size(min = 8, max = 100) String password,
                        @NotBlank @Size(max = 80) String displayName, @NotBlank @Size(max = 120) String organizationName,
                        String emailDomain, @Min(0) @Max(52) int sessionsPerMemberPerYear,
                        @Min(0) int coveredAmountPerSessionInr, @NotNull ConsentIn consent) {}

    public record TherapistIn(@Email @NotBlank String email, @Size(min = 8, max = 100) String password,
                              @NotBlank @Size(max = 80) String displayName, @NotBlank String specialties,
                              String languages, @Size(max = 2000) String bio, @NotBlank String licenseNumber,
                              @Min(0) int feeInr, @NotNull ConsentIn consent) {}

    public record LoginIn(@Email @NotBlank String email, @NotBlank String password) {}

    @PostMapping("/auth/register/employee")
    public Map<String, Object> registerEmployee(@Valid @RequestBody EmployeeIn in) {
        return session(auth.registerEmployee(in.email(), in.password(), in.displayName(), in.joinCode(), in.preferredLanguage(), in.consent().toConsent()));
    }

    @PostMapping("/auth/register/organization")
    public Map<String, Object> registerOrg(@Valid @RequestBody OrgIn in) {
        return session(auth.registerOrganization(in.email(), in.password(), in.displayName(), in.organizationName(),
                in.emailDomain(), in.sessionsPerMemberPerYear(), in.coveredAmountPerSessionInr(), in.consent().toConsent()));
    }

    @PostMapping("/auth/register/therapist")
    public Map<String, Object> registerTherapist(@Valid @RequestBody TherapistIn in) {
        return session(auth.registerTherapist(in.email(), in.password(), in.displayName(), in.specialties(), in.languages(),
                in.bio(), in.licenseNumber(), in.feeInr(), in.consent().toConsent()));
    }

    @PostMapping("/auth/login")
    public Map<String, Object> login(@Valid @RequestBody LoginIn in, jakarta.servlet.http.HttpServletRequest req) {
        String email = in.email().trim().toLowerCase(java.util.Locale.ROOT);
        String ip = req.getRemoteAddr();
        if (throttle.isBlocked(email, ip)) {
            throw ApiException.tooMany("Too many failed attempts. Please wait 15 minutes and try again.");
        }
        try {
            User u = auth.login(email, in.password());
            throttle.recordSuccess(email);
            return session(u);
        } catch (ApiException e) {
            throttle.recordFailure(email, ip);
            throw e;
        }
    }

    @GetMapping("/me")
    public Map<String, Object> me() {
        return Views.user(current.get());
    }

    private Map<String, Object> session(User u) {
        return Map.of("token", tokens.issue(u), "user", Views.user(u));
    }
}
