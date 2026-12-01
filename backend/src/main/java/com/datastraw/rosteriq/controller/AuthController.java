package com.datastraw.rosteriq.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import com.datastraw.rosteriq.service.AuthService;
import com.datastraw.rosteriq.security.AccountIdentity;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService service;

    @PostMapping("/login")
    @io.swagger.v3.oas.annotations.security.SecurityRequirements
    public AuthService.Token login(@Valid @RequestBody AuthService.Login request) {
        return service.login(request);
    }

    @GetMapping("/me")
    public AccountIdentity me() {
        return AccountIdentity.current();
    }
}
