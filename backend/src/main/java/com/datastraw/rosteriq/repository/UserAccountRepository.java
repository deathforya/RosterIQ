package com.datastraw.rosteriq.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.datastraw.rosteriq.entity.UserAccount;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {

    @EntityGraph(attributePaths = "employee")
    Optional<UserAccount> findByUsername(String username);

    boolean existsByUsername(String username);
}
