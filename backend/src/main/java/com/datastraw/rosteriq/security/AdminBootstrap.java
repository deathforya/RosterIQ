package com.datastraw.rosteriq.security;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.datastraw.rosteriq.entity.UserAccount;
import com.datastraw.rosteriq.entity.enums.UserRole;
import com.datastraw.rosteriq.repository.UserAccountRepository;

@Component
@ConditionalOnProperty(name = "rosteriq.admin.bootstrap.enabled", havingValue = "true")
public class AdminBootstrap implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserAccountRepository accounts;
    private final PasswordEncoder passwords;
    private final String username;
    private final String password;

    public AdminBootstrap(UserAccountRepository accounts,
            PasswordEncoder passwords,
            @Value("${rosteriq.admin.bootstrap.username:}") String username,
            @Value("${rosteriq.admin.bootstrap.password:}") String password) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.username = username;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(String... args) {
        String normalizedUsername = username == null ? "" : username.trim();

        if (normalizedUsername.isEmpty() || password == null || password.isBlank()) {
            throw new IllegalStateException("Admin bootstrap is enabled but credentials are missing");
        }

        if (accounts.existsByUsername(normalizedUsername)) {
            log.info("Admin bootstrap skipped: username already exists");
            return;
        }

        if (accounts.existsByRole(UserRole.ADMIN)) {
            log.info("Admin bootstrap skipped: an ADMIN account already exists");
            return;
        }

        UserAccount account = new UserAccount();
        account.setId(UUID.randomUUID());
        account.setUsername(normalizedUsername);
        account.setPasswordHash(passwords.encode(password));
        account.setRole(UserRole.ADMIN);
        account.setEmployee(null);
        account.setEnabled(true);

        accounts.saveAndFlush(account);
        log.info("Admin bootstrap completed: created enabled ADMIN account");
    }
}
