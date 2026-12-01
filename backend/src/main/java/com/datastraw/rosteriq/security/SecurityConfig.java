package com.datastraw.rosteriq.security;

import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;
import com.datastraw.rosteriq.repository.UserAccountRepository;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwords() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwt, UserAccountRepository accounts,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver errors) throws Exception {
        http
                .cors(org.springframework.security.config.Customizer.withDefaults())
                .addFilterBefore(new BearerFilter(jwt, accounts, errors), UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(config -> config
                        .authenticationEntryPoint((req, res, ex) -> errors.resolveException(req, res, null, ex))
                        .accessDeniedHandler((req, res, ex) -> errors.resolveException(req, res, null, ex)))
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/health", "/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/me", "/api/v1/brands/**", "/api/v1/processes/**",
                                "/api/v1/pods/{id}", "/api/v1/employees/{id}",
                                "/api/v1/holidays/**", "/api/v1/brand-process-rules/**", "/api/v1/coverage-requirements/**",
"/api/v1/availability/employee/**", "/api/v1/assignments/employee/**",
"/api/v1/weekly-offs/employee/**", "/api/v1/leaves/employee/**",
"/api/v1/rosters/**").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/leaves").authenticated()
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/leaves/*/approve", "/api/v1/leaves/*/reject",
                                "/api/v1/leaves/*/cancel").authenticated()
                        .anyRequest().hasAnyRole("ADMIN", "OPERATIONS_MANAGER"))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable);

        return http.build();
    }
}
