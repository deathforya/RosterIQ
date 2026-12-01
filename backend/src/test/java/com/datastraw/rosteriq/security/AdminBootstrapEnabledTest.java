package com.datastraw.rosteriq.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.datastraw.rosteriq.entity.UserAccount;
import com.datastraw.rosteriq.entity.enums.UserRole;
import com.datastraw.rosteriq.repository.UserAccountRepository;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:rosteriq-admin-bootstrap;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "rosteriq.admin.bootstrap.enabled=true",
        "rosteriq.admin.bootstrap.username=bootstrap@example.test",
        "rosteriq.admin.bootstrap.password=BootstrapPass123!"
})
class AdminBootstrapEnabledTest {

    @Autowired
    private AdminBootstrap bootstrap;

    @Autowired
    private UserAccountRepository accounts;

    @Autowired
    private PasswordEncoder passwords;

    @Test
    void createsEnabledAdminWithHashedPassword() {
        UserAccount account = accounts.findByUsername("bootstrap@example.test").orElseThrow();

        assertThat(account.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(account.isEnabled()).isTrue();
        assertThat(account.getEmployee()).isNull();
        assertThat(account.getPasswordHash()).isNotEqualTo("BootstrapPass123!");
        assertThat(passwords.matches("BootstrapPass123!", account.getPasswordHash())).isTrue();
    }

    @Test
    void runningBootstrapAgainDoesNotCreateDuplicateAdmin() {
        bootstrap.run();

        assertThat(adminCount()).isEqualTo(1);
        assertThat(accounts.count()).isEqualTo(1);
    }

    @Test
    void existingUsernameIsNotOverwritten() {
        UserAccount original = accounts.findByUsername("bootstrap@example.test").orElseThrow();
        String originalHash = original.getPasswordHash();

        AdminBootstrap replay = new AdminBootstrap(
                accounts,
                passwords,
                "bootstrap@example.test",
                "DifferentPassword123!");
        replay.run();

        UserAccount after = accounts.findByUsername("bootstrap@example.test").orElseThrow();
        assertThat(after.getPasswordHash()).isEqualTo(originalHash);
        assertThat(adminCount()).isEqualTo(1);
    }

    @Test
    void existingAdminPreventsDuplicateAdmin() {
        AdminBootstrap second = new AdminBootstrap(
                accounts,
                passwords,
                "second-admin@example.test",
                "AnotherPassword123!");
        second.run();

        assertThat(accounts.findByUsername("second-admin@example.test")).isEmpty();
        assertThat(adminCount()).isEqualTo(1);
        assertThat(accounts.count()).isEqualTo(1);
    }

    private long adminCount() {
        return accounts.findAll().stream()
                .filter(account -> account.getRole() == UserRole.ADMIN)
                .count();
    }
}
