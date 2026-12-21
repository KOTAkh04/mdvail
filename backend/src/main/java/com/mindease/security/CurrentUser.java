package com.mindease.security;

import com.mindease.domain.User;
import com.mindease.repo.UserRepository;
import com.mindease.web.ApiException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** Resolves the logged-in user from the JWT. */
@Component
public class CurrentUser {
    private final UserRepository users;

    public CurrentUser(UserRepository users) {
        this.users = users;
    }

    public User get() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (!(principal instanceof Jwt jwt)) throw ApiException.unauthorized();
        User u = users.findById(Long.valueOf(jwt.getSubject())).orElseThrow(ApiException::unauthorized);
        // Cheap activity tracking without a write on every request.
        if (u.getLastActiveAt() == null || u.getLastActiveAt().isBefore(Instant.now().minus(10, ChronoUnit.MINUTES))) {
            u.setLastActiveAt(Instant.now());
            users.save(u);
        }
        return u;
    }
}
