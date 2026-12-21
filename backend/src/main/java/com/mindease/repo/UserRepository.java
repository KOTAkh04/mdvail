package com.mindease.repo;

import com.mindease.domain.Role;
import com.mindease.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    long countByRole(Role role);
    long countByOrganizationIdAndRole(Long organizationId, Role role);
}
