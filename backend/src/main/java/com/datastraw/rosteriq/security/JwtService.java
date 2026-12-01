package com.datastraw.rosteriq.security;

import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import com.datastraw.rosteriq.config.JwtProperties;

@Service
public class JwtService {
    private final SecretKey key;
    private final long lifetime;

    public JwtService(JwtProperties properties) {
        key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.secret()));
        lifetime = properties.expirationMs();
    }

    public String issue(UUID accountId) {
        Instant now = Instant.now();
        return Jwts.builder().subject(accountId.toString()).issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(lifetime))).signWith(key).compact();
    }

    public UUID subject(String token) {
        return UUID.fromString(Jwts.parser().verifyWith(key).build()
                .parseSignedClaims(token).getPayload().getSubject());
    }
}
