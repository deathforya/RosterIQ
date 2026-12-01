package com.datastraw.rosteriq.service;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.datastraw.rosteriq.repository.UserAccountRepository;
import com.datastraw.rosteriq.security.JwtService;

@Service
public class AuthService {
    public record Login(@NotBlank @Email @Size(max = 100) String username, @NotBlank @Size(max = 72) String password) {
        @Override public String toString() { return "Login[redacted]"; }
    }

    public record Token(String accessToken, String tokenType) {
        @Override public String toString() { return "Token[redacted]"; }
    }

    private final UserAccountRepository accounts;
    private final PasswordEncoder passwords;
    private final JwtService jwt;
    private final String dummyHash;

    public AuthService(UserAccountRepository accounts, PasswordEncoder passwords, JwtService jwt) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.jwt = jwt;
        dummyHash = passwords.encode(java.util.UUID.randomUUID().toString());
    }

    @Transactional(readOnly = true)
    public Token login(Login request) {
        var account = accounts.findByUsername(request.username()).orElse(null);
        boolean matches = passwords.matches(request.password(), account == null ? dummyHash : account.getPasswordHash());
        if (!matches || account == null || !account.isEnabled()) {
            throw new BadCredentialsException("Invalid credentials");
        }
        return new Token(jwt.issue(account.getId()), "Bearer");
    }
}
