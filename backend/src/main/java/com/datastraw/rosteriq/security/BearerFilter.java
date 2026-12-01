package com.datastraw.rosteriq.security;

import java.io.IOException;
import java.util.List;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;
import com.datastraw.rosteriq.entity.UserAccount;
import com.datastraw.rosteriq.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
class BearerFilter extends OncePerRequestFilter {
    private final JwtService jwt;
    private final UserAccountRepository accounts;
    private final HandlerExceptionResolver errors;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws IOException, ServletException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                UserAccount account = accounts.findById(jwt.subject(header.substring(7)))
                        .filter(UserAccount::isEnabled).orElseThrow(() -> new BadCredentialsException("Invalid token"));
                var identity = AccountIdentity.from(account);
                var authority = new SimpleGrantedAuthority("ROLE_" + identity.role());
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(identity, null, List.of(authority)));
            } catch (JwtException | IllegalArgumentException | BadCredentialsException invalid) {
                errors.resolveException(request, response, null, new BadCredentialsException("Invalid token"));
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
